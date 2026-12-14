package com.creditsandpayments.credits.repository;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Two clients changing the same application at the same time, against a real PostgreSQL.
 *
 * <p>Unlike {@link JdbcCreditApplicationRepositoryTest}, these tests do not run inside a
 * rolled-back transaction ({@code NOT_SUPPORTED}): every write is committed, so each thread,
 * on its own connection, sees what the others committed. Each test uses a new application,
 * so the data they leave behind does not matter.</p>
 */
@JdbcTest
@Import(JdbcCreditApplicationRepository.class)
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CreditApplicationRaceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00.123456Z");
    private static final Instant LATER = Instant.parse("2026-12-13T19:05:00.654321Z");
    private static final BigDecimal NEW_AMOUNT = new BigDecimal("300000.00");
    private static final Duration HOLD = Duration.ofSeconds(2);

    @Autowired
    JdbcCreditApplicationRepository repository;

    @Autowired
    JdbcClient jdbcClient;

    @Autowired
    PlatformTransactionManager transactionManager;


    /**
     * Experiment (b): the evaluator's guarded update runs in a transaction that stays open,
     * without committing, for {@link #HOLD}. Meanwhile the customer's guarded update arrives
     * with the same version.
     */
    @Test
    void guardedUpdateWaitsForTheOtherTransactionAndThenChangesNothing() throws Exception {
        CreditApplication original = submitted();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        CountDownLatch evaluatorUpdated = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Integer> evaluator = executor.submit(() -> transaction.execute(status -> {
                int rows = repository.approve(original.id(), 1, LATER);
                evaluatorUpdated.countDown();
                pause(HOLD);
                return rows;
            }));

            assertThat(evaluatorUpdated.await(5, SECONDS)).isTrue();
            long start = System.nanoTime();
            int customerRows = repository.updateTerms(original.id(), 1, NEW_AMOUNT, 24, LATER);
            Duration waited = Duration.ofNanos(System.nanoTime() - start);
            int evaluatorRows = evaluator.get(10, SECONDS);
            CreditApplication result = repository.findById(original.id()).orElseThrow();

            System.out.printf("%n(b) customer's UPDATE took %d ms and changed %d rows; evaluator changed %d%n",
                    waited.toMillis(), customerRows, evaluatorRows);
            System.out.printf("(b) stored: status=%s, amount=%s, termMonths=%d, version=%d%n",
                    result.status(), result.amount(), result.termMonths(), result.version());

            assertThat(evaluatorRows).isEqualTo(1);
            assertThat(customerRows).isZero();
            assertThat(waited).isGreaterThanOrEqualTo(HOLD.minusMillis(200));
            assertThat(result.status()).isEqualTo(ApplicationStatus.APPROVED);
            assertThat(result.amount()).isEqualByComparingTo("100000.00");
            assertThat(result.version()).isEqualTo(2);
        }
    }

    private CreditApplication readAndCheckVersion(UUID id, int expectedVersion, CountDownLatch bothRead)
            throws InterruptedException {
        CreditApplication read = repository.findById(id).orElseThrow();
        if (read.version() != expectedVersion) {
            throw new IllegalStateException("Version changed before the check");
        }
        bothRead.countDown();
        assertThat(bothRead.await(5, SECONDS)).isTrue();
        return read;
    }

    private int saveWholeRowById(CreditApplication application) {
        return jdbcClient.sql("""
                        UPDATE credit_applications
                        SET amount = :amount, term_months = :termMonths, status = :status,
                            version = :version, updated_at = :updatedAt
                        WHERE id = :id
                        """)
                .param("amount", application.amount())
                .param("termMonths", application.termMonths())
                .param("status", application.status().name())
                .param("version", application.version())
                .param("updatedAt", application.updatedAt().atOffset(ZoneOffset.UTC))
                .param("id", application.id())
                .update();
    }

    private CreditApplication submitted() {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);
        repository.save(application);
        return application;
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
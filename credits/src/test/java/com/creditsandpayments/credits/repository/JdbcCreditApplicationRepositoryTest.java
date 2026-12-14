package com.creditsandpayments.credits.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * {@link JdbcCreditApplicationRepository} against a real PostgreSQL, the same image as the compose.
 * Each test rolls back, so tests do not depend on each other. These tests run one change after
 * another on a single connection; they do not prove what happens with concurrent changes.
 */
@JdbcTest
@Import(JdbcCreditApplicationRepository.class)
@Testcontainers
class JdbcCreditApplicationRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    /** Microsecond precision, like the service: it is what timestamptz stores. */
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00.123456Z");
    private static final Instant LATER = Instant.parse("2026-12-13T19:05:00.654321Z");

    @Autowired
    JdbcCreditApplicationRepository repository;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void shouldSaveAndFindApplicationById() {
        CreditApplication application = submitted();

        assertThat(repository.findById(application.id())).contains(application);
    }

    @Test
    void shouldReturnEmptyWhenApplicationIdDoesNotExist() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void approveWithTheCurrentVersionChangesStateVersionAndUpdatedAt() {
        CreditApplication application = submitted();

        assertThat(repository.approve(application.id(), 1, LATER)).isEqualTo(1);

        CreditApplication approved = repository.findById(application.id()).orElseThrow();
        assertThat(approved.status()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(approved.version()).isEqualTo(2);
        assertThat(approved.updatedAt()).isEqualTo(LATER);
        assertThat(approved.createdAt()).isEqualTo(NOW);
    }

    @Test
    void approveWithAnOldVersionChangesNothing() {
        CreditApplication application = submitted();
        repository.updateTerms(application.id(), 1, new BigDecimal("300000.00"), 24, LATER);

        assertThat(repository.approve(application.id(), 1, LATER)).isZero();
        assertThat(repository.findById(application.id()).orElseThrow().status())
                .isEqualTo(ApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void approveAnAlreadyApprovedApplicationChangesNothingEvenWithTheCurrentVersion() {
        CreditApplication application = submitted();
        repository.approve(application.id(), 1, LATER);

        assertThat(repository.approve(application.id(), 2, LATER)).isZero();
    }

    @Test
    void updateTermsChangesAmountAndTermAndIncreasesTheVersion() {
        CreditApplication application = submitted();

        assertThat(repository.updateTerms(application.id(), 1, new BigDecimal("300000.00"), 24, LATER)).isEqualTo(1);

        CreditApplication updated = repository.findById(application.id()).orElseThrow();
        assertThat(updated.amount()).isEqualByComparingTo("300000.00");
        assertThat(updated.termMonths()).isEqualTo(24);
        assertThat(updated.version()).isEqualTo(2);
    }

    @Test
    void cancelWorksAfterApprovalWithoutAnyVersion() {
        CreditApplication application = submitted();
        repository.approve(application.id(), 1, LATER);

        assertThat(repository.cancel(application.id(), LATER)).isEqualTo(1);

        CreditApplication cancelled = repository.findById(application.id()).orElseThrow();
        assertThat(cancelled.status()).isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(cancelled.version()).isEqualTo(3);
    }

    @Test
    void cancelARejectedApplicationChangesNothing() {
        CreditApplication application = submitted();
        repository.reject(application.id(), 1, LATER);

        assertThat(repository.cancel(application.id(), LATER)).isZero();
    }

    /**
     * The table only accepts known states, even for writes that bypass the model.
     */
    @Test
    void databaseRejectsUnknownStatus() {
        assertThatThrownBy(() -> jdbcClient.sql("""
                        INSERT INTO credit_applications
                            (id, customer_id, amount, term_months, status, version, created_at, updated_at)
                        VALUES (:id, :customerId, 100000.00, 12, 'PENDING', 1, now(), now())
                        """)
                .param("id", UUID.randomUUID())
                .param("customerId", CUSTOMER_ID)
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("credit_applications_status_check");
    }

    private CreditApplication submitted() {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);
        repository.save(application);
        return application;
    }
}

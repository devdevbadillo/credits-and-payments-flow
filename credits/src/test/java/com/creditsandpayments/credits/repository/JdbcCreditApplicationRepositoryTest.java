package com.creditsandpayments.credits.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
 * Each test rolls back, so tests do not depend on each other.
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

    @Autowired
    JdbcCreditApplicationRepository repository;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void shouldSaveAndFindApplicationById() {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);
        repository.save(application);

        assertThat(repository.findById(application.id())).contains(application);
    }

    @Test
    void shouldReturnEmptyWhenApplicationIdDoesNotExist() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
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
}

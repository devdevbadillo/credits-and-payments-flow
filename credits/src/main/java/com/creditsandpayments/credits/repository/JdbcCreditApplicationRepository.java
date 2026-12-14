package com.creditsandpayments.credits.repository;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Credit application repository backed by the service's own PostgreSQL database, with plain SQL.
 *
 * <p>The states each guard accepts come from {@link ApplicationStatus}, so the transition rules
 * live in one place. Instants travel as {@link OffsetDateTime} in UTC: the PostgreSQL driver maps
 * that type to {@code timestamptz}, while {@link Instant} is not supported as a JDBC parameter.</p>
 */
@Repository
public class JdbcCreditApplicationRepository implements CreditApplicationRepository {

    private static final List<String> OPEN_FOR_DECISION = statusesWhere(ApplicationStatus::isOpenForDecision);
    private static final List<String> CANCELLABLE = statusesWhere(ApplicationStatus::canBeCancelled);

    private final JdbcClient jdbcClient;

    JdbcCreditApplicationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void save(CreditApplication application) {
        jdbcClient.sql("""
                        INSERT INTO credit_applications
                            (id, customer_id, amount, term_months, status, version, created_at, updated_at)
                        VALUES
                            (:id, :customerId, :amount, :termMonths, :status, :version, :createdAt, :updatedAt)
                        """)
                .param("id", application.id())
                .param("customerId", application.customerId())
                .param("amount", application.amount())
                .param("termMonths", application.termMonths())
                .param("status", application.status().name())
                .param("version", application.version())
                .param("createdAt", toUtc(application.createdAt()))
                .param("updatedAt", toUtc(application.updatedAt()))
                .update();
    }

    @Override
    public Optional<CreditApplication> findById(UUID id) {
        return jdbcClient.sql("""
                        SELECT id, customer_id, amount, term_months, status, version, created_at, updated_at
                        FROM credit_applications
                        WHERE id = :id
                        """)
                .param("id", id)
                .query(JdbcCreditApplicationRepository::mapRow)
                .optional();
    }

    @Override
    public int approve(UUID id, int expectedVersion, Instant now) {
        return decide(id, expectedVersion, ApplicationStatus.APPROVED, now);
    }

    @Override
    public int reject(UUID id, int expectedVersion, Instant now) {
        return decide(id, expectedVersion, ApplicationStatus.REJECTED, now);
    }

    @Override
    public int updateTerms(UUID id, int expectedVersion, BigDecimal amount, int termMonths, Instant now) {
        return jdbcClient.sql("""
                        UPDATE credit_applications
                        SET amount = :amount, term_months = :termMonths,
                            version = version + 1, updated_at = :updatedAt
                        WHERE id = :id AND version = :expectedVersion AND status IN (:openForDecision)
                        """)
                .param("amount", amount)
                .param("termMonths", termMonths)
                .param("updatedAt", toUtc(now))
                .param("id", id)
                .param("expectedVersion", expectedVersion)
                .param("openForDecision", OPEN_FOR_DECISION)
                .update();
    }

    @Override
    public int cancel(UUID id, Instant now) {
        return jdbcClient.sql("""
                        UPDATE credit_applications
                        SET status = :cancelled, version = version + 1, updated_at = :updatedAt
                        WHERE id = :id AND status IN (:cancellable)
                        """)
                .param("cancelled", ApplicationStatus.CANCELLED.name())
                .param("updatedAt", toUtc(now))
                .param("id", id)
                .param("cancellable", CANCELLABLE)
                .update();
    }

    /**
     * Approval and rejection: the evaluator decides on what they read, so the version must match.
     */
    private int decide(UUID id, int expectedVersion, ApplicationStatus decision, Instant now) {
        return jdbcClient.sql("""
                        UPDATE credit_applications
                        SET status = :status, version = version + 1, updated_at = :updatedAt
                        WHERE id = :id AND version = :expectedVersion AND status IN (:openForDecision)
                        """)
                .param("status", decision.name())
                .param("updatedAt", toUtc(now))
                .param("id", id)
                .param("expectedVersion", expectedVersion)
                .param("openForDecision", OPEN_FOR_DECISION)
                .update();
    }

    private static CreditApplication mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new CreditApplication(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getBigDecimal("amount"),
                rs.getInt("term_months"),
                ApplicationStatus.valueOf(rs.getString("status")),
                rs.getInt("version"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }

    private static List<String> statusesWhere(Predicate<ApplicationStatus> rule) {
        return Arrays.stream(ApplicationStatus.values()).filter(rule).map(Enum::name).toList();
    }

    private static OffsetDateTime toUtc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}

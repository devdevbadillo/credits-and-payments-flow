package com.creditsandpayments.credits.repository;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Credit application repository backed by the service's own PostgreSQL database, with plain SQL.
 *
 * <p>Instants travel as {@link OffsetDateTime} in UTC: the PostgreSQL driver maps that type to
 * {@code timestamptz}, while {@link Instant} is not supported as a JDBC parameter.</p>
 */
@Repository
public class JdbcCreditApplicationRepository implements CreditApplicationRepository {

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

    private static OffsetDateTime toUtc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}

package com.creditsandpayments.credits.repository;

import com.creditsandpayments.credits.model.CreditApplication;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Credit application persistence boundary.
 *
 * <p>Every change is a single guarded {@code UPDATE}: it applies only if the application is
 * still in a state that allows it (and, when given, still at the expected version), and it
 * increases the version. Each method returns the rows changed: 1, or 0 if the guard did not match.
 * A 0 says nothing about why; the caller reads the application again to find out.</p>
 */
public interface CreditApplicationRepository {

    /**
     * Stores a new application. The id is already assigned by {@link CreditApplication#submit}.
     */
    void save(CreditApplication application);

    Optional<CreditApplication> findById(UUID id);

    int approve(UUID id, int expectedVersion, Instant now);

    int reject(UUID id, int expectedVersion, Instant now);

    int updateTerms(UUID id, int expectedVersion, BigDecimal amount, int termMonths, Instant now);

    /**
     * Guarded by state only: the customer's intention does not depend on what they read.
     */
    int cancel(UUID id, Instant now);
}

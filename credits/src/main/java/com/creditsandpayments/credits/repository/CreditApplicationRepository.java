package com.creditsandpayments.credits.repository;

import com.creditsandpayments.credits.model.CreditApplication;
import java.util.Optional;
import java.util.UUID;

/**
 * Credit application persistence boundary.
 */
public interface CreditApplicationRepository {

    /**
     * Stores a new application. The id is already assigned by {@link CreditApplication#submit}.
     */
    void save(CreditApplication application);

    Optional<CreditApplication> findById(UUID id);
}

package com.creditsandpayments.credits.service;

import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.repository.CreditApplicationRepository;
import com.creditsandpayments.credits.service.exception.ApplicationVersionMismatchException;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.InvalidStatusTransitionException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Submission, lookup and lifecycle of credit applications.
 *
 * <p>Changes are never retried automatically. Approval, rejection and new terms depend on the
 * version the client read: retrying with a fresh read would apply them to data nobody reviewed.
 * Cancellation does not depend on what was read, and its guard already accepts every state
 * from which the customer can cancel, so it has nothing to retry.</p>
 */
@Service
public class CreditApplicationService {

    private final CreditApplicationRepository repository;
    private final CustomerLookup customerLookup;
    private final Clock clock;

    public CreditApplicationService(CreditApplicationRepository repository,
                                    CustomerLookup customerLookup,
                                    Clock clock) {
        this.repository = repository;
        this.customerLookup = customerLookup;
        this.clock = clock;
    }

    /**
     * Submits an application for an existing customer; it starts under review.
     *
     * @throws com.creditsandpayments.credits.service.exception.CustomerNotFoundException     if the customer does not exist
     * @throws com.creditsandpayments.credits.service.exception.CustomersUnavailableException if the customers service cannot answer
     */
    public CreditApplication submit(UUID customerId, BigDecimal amount, int termMonths) {
        customerLookup.fetch(customerId);
        CreditApplication application = CreditApplication.submit(customerId, amount, termMonths, now());
        repository.save(application);
        return application;
    }

    /**
     * @throws CreditApplicationNotFoundException if the application does not exist
     */
    public CreditApplication findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new CreditApplicationNotFoundException(id));
    }

    public CreditApplication approve(UUID id, int expectedVersion) {
        int updated = repository.approve(id, expectedVersion, now());
        return afterGuardedUpdate(id, expectedVersion, updated, "approved");
    }

    public CreditApplication reject(UUID id, int expectedVersion) {
        int updated = repository.reject(id, expectedVersion, now());
        return afterGuardedUpdate(id, expectedVersion, updated, "rejected");
    }

    /**
     * The customer corrects amount and term while the application is under review.
     */
    public CreditApplication updateTerms(UUID id, int expectedVersion, BigDecimal amount, int termMonths) {
        int updated = repository.updateTerms(id, expectedVersion, amount, termMonths, now());
        return afterGuardedUpdate(id, expectedVersion, updated, "changed");
    }

    /**
     * @throws InvalidStatusTransitionException if the application can no longer be cancelled
     */
    public CreditApplication cancel(UUID id) {
        int updated = repository.cancel(id, now());
        CreditApplication application = findById(id);
        if (updated == 1) {
            return application;
        }
        throw new InvalidStatusTransitionException(
                "Credit application " + id + " is " + application.status() + " and cannot be cancelled");
    }

    /**
     * Reads the application again after a guarded update. If the update changed nothing, the
     * {@code WHERE} already protected the data and this read only explains why: the state no
     * longer allows the action, or someone changed the application since the client read it.
     * With no rows changed there is never a success.
     *
     * @throws CreditApplicationNotFoundException   if the application does not exist
     * @throws InvalidStatusTransitionException     if its state no longer allows the action
     * @throws ApplicationVersionMismatchException if it changed since the client read it
     */
    private CreditApplication afterGuardedUpdate(UUID id, int expectedVersion, int updated, String action) {
        CreditApplication application = findById(id);
        if (updated == 1) {
            return application;
        }
        if (!application.status().isOpenForDecision()) {
            throw new InvalidStatusTransitionException(
                    "Credit application " + id + " is " + application.status() + " and cannot be " + action);
        }
        throw new ApplicationVersionMismatchException("Credit application " + id + " was modified: expected version "
                + expectedVersion + ", current version " + application.version());
    }

    /**
     * Current instant at the precision {@code timestamptz} stores (microseconds), so what is
     * returned matches what is read back later.
     */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}

package com.creditsandpayments.credits.model;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.NoArgGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A customer's request for a credit: the amount and term they ask for, and where it stands.
 *
 * <p>{@code version} starts at 1 and increases on every update; it is what the API exposes as
 * the {@code ETag}. Rate and payment are not part of the application: the binding ones come
 * with the offer, after the evaluation.</p>
 */
public record CreditApplication(
        UUID id,
        UUID customerId,
        BigDecimal amount,
        int termMonths,
        ApplicationStatus status,
        int version,
        Instant createdAt,
        Instant updatedAt) {

    /** Version of a newly submitted application. */
    public static final int INITIAL_VERSION = 1;

    /**
     * One shared generator: within the same millisecond it keeps the ids increasing (ADR-006).
     */
    private static final NoArgGenerator ID_GENERATOR = Generators.timeBasedEpochGenerator();

    /**
     * Creates a new application, under review, with a UUID v7 id.
     */
    public static CreditApplication submit(UUID customerId, BigDecimal amount, int termMonths, Instant now) {
        return new CreditApplication(ID_GENERATOR.generate(), customerId, amount, termMonths,
                ApplicationStatus.UNDER_REVIEW, INITIAL_VERSION, now, now);
    }
}

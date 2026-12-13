package com.creditsandpayments.credits.controller.response;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Credit application representation exposed by the API. The version travels in the
 * {@code ETag} header, not in the body.
 */
public record CreditApplicationResponse(
        UUID id,
        UUID customerId,
        BigDecimal amount,
        int termMonths,
        ApplicationStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static CreditApplicationResponse from(CreditApplication application) {
        return new CreditApplicationResponse(
                application.id(),
                application.customerId(),
                application.amount(),
                application.termMonths(),
                application.status(),
                application.createdAt(),
                application.updatedAt());
    }
}

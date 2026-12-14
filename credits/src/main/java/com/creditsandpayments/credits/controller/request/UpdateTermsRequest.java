package com.creditsandpayments.credits.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * Body of {@code PUT /credits/applications/{id}/terms}: the corrected amount and term.
 */
public record UpdateTermsRequest(
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull @Min(1) Integer termMonths) {
}

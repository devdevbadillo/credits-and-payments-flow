package com.creditsandpayments.credits.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Body of {@code POST /credits/applications}: what the customer asks for.
 *
 * <p>The amount is limited to what {@code numeric(19, 2)} stores, so it is rejected
 * instead of being rounded silently by the database.</p>
 */
public record SubmitCreditApplicationRequest(
        @NotNull UUID customerId,
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull @Min(1) Integer termMonths) {
}

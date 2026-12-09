package com.creditsandpayments.credits.controller.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Body of {@code POST /credits/simulations}.
 */
public record SimulationRequest(
        @NotNull UUID customerId,
        @NotNull @Positive BigDecimal amount,
        @NotNull @Min(1) Integer termMonths) {
}

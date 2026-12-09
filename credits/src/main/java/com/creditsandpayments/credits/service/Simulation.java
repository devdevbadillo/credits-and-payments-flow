package com.creditsandpayments.credits.service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Result of a fixed-payment loan simulation.
 */
public record Simulation(
        UUID customerId,
        String customerName,
        BigDecimal amount,
        int termMonths,
        BigDecimal annualRate,
        BigDecimal monthlyPayment) {
}

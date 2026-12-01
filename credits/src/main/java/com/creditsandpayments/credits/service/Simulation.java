package com.creditsandpayments.credits.service;

import java.math.BigDecimal;

/**
 * Result of a fixed-payment loan simulation.
 */
public record Simulation(
        Long customerId,
        String customerName,
        BigDecimal amount,
        int termMonths,
        BigDecimal annualRate,
        BigDecimal monthlyPayment) {
}

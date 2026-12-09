package com.creditsandpayments.credits.controller.response;

import com.creditsandpayments.credits.service.Simulation;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Simulation representation exposed by the API.
 */
public record SimulationResponse(
        UUID customerId,
        String customerName,
        BigDecimal amount,
        int termMonths,
        BigDecimal annualRate,
        BigDecimal monthlyPayment) {

    public static SimulationResponse from(Simulation simulation) {
        return new SimulationResponse(
                simulation.customerId(),
                simulation.customerName(),
                simulation.amount(),
                simulation.termMonths(),
                simulation.annualRate(),
                simulation.monthlyPayment());
    }
}

package com.creditsandpayments.credits.service;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.config.SimulationProperties;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Loan simulation with fixed monthly payments (French amortization).
 */
@Service
public class SimulationService {

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    private final CustomerLookup customerLookup;
    private final SimulationProperties simulationProperties;

    public SimulationService(CustomerLookup customerLookup, SimulationProperties simulationProperties) {
        this.customerLookup = customerLookup;
        this.simulationProperties = simulationProperties;
    }

    public Simulation simulate(UUID customerId, BigDecimal amount, int termMonths) {
        CustomerDto customer = customerLookup.fetch(customerId);
        BigDecimal annualRate = simulationProperties.annualRate();
        BigDecimal monthlyPayment = monthlyPayment(amount, annualRate, termMonths);
        return new Simulation(customerId, customer.fullName(), amount, termMonths,
                annualRate, monthlyPayment);
    }

    /**
     * {@code payment = amount * r / (1 - (1 + r)^-n)}, with {@code r} the monthly rate.
     */
    private static BigDecimal monthlyPayment(BigDecimal amount, BigDecimal annualRate, int termMonths) {
        BigDecimal monthlyRate = annualRate.divide(MONTHS_PER_YEAR, MathContext.DECIMAL64);
        BigDecimal discountFactor = BigDecimal.ONE.divide(
                BigDecimal.ONE.add(monthlyRate).pow(termMonths, MathContext.DECIMAL64),
                MathContext.DECIMAL64);
        return amount.multiply(monthlyRate)
                .divide(BigDecimal.ONE.subtract(discountFactor), MathContext.DECIMAL64)
                .setScale(2, RoundingMode.HALF_UP);
    }
}

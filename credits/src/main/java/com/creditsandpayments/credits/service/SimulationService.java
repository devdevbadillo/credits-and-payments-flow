package com.creditsandpayments.credits.service;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.client.customers.CustomersClient;
import com.creditsandpayments.credits.config.SimulationProperties;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.UUID;

import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Loan simulation with fixed monthly payments (French amortization).
 */
@Service
public class SimulationService {

    private static final Logger log = LoggerFactory.getLogger(SimulationService.class);
    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    private final CustomersClient customersClient;
    private final SimulationProperties simulationProperties;

    public SimulationService(CustomersClient customersClient, SimulationProperties simulationProperties) {
        this.customersClient = customersClient;
        this.simulationProperties = simulationProperties;
    }

    public Simulation simulate(UUID customerId, BigDecimal amount, int termMonths) {
        CustomerDto customer = fetchCustomer(customerId);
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

    private CustomerDto fetchCustomer(UUID customerId) {
        try {
            ResponseEntity<CustomerDto> response = customersClient.findById(customerId);
            log.info("Customer {} served by instance {}", customerId, response.getHeaders().getFirst(CustomersClient.INSTANCE_HEADER));
            return response.getBody();
        }catch (HttpClientErrorException.NotFound e) {
            throw new CustomerNotFoundException(customerId);
        }catch (HttpServerErrorException | ResourceAccessException | IllegalStateException ex){
            // IllegalStateException: thrown by the load balancer when no instance is available; safe here because the try only wraps the client call
            throw new CustomersUnavailableException("Customers service unavailable", ex);
        }
    }
}

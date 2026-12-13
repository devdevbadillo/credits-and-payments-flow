package com.creditsandpayments.credits.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.client.customers.CustomersClient;
import com.creditsandpayments.credits.config.SimulationProperties;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Unit tests with the customers service mocked; no Spring context needed.
 */
class SimulationServiceTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100000");
    private static final UUID MISSING_CUSTOMER_ID = UUID.fromString("019b0a3c-9999-7a10-8b3d-4c5e6f708192");
    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");

    private CustomersClient customersClient;
    private SimulationService service;

    @BeforeEach
    void setUp() {
        customersClient = mock(CustomersClient.class);
        service = new SimulationService(
                new CustomerLookup(customersClient), new SimulationProperties(new BigDecimal("0.24")));
        when(customersClient.findById(CUSTOMER_ID)).thenReturn(ResponseEntity.ok()
                .header(CustomersClient.INSTANCE_HEADER, "8081")
                .body(new CustomerDto(CUSTOMER_ID, "Ana López")));
    }

    @Test
    void simulateCalculatesFixedMonthlyPaymentForTwelveMonths() {
        Simulation simulation = service.simulate(CUSTOMER_ID, AMOUNT, 12);

        assertThat(simulation.monthlyPayment()).isEqualByComparingTo("9455.96");
    }

    @Test
    void simulateCalculatesFixedMonthlyPaymentForTwentyFourMonths() {
        Simulation simulation = service.simulate(CUSTOMER_ID, new BigDecimal("50000"), 24);

        assertThat(simulation.monthlyPayment()).isEqualByComparingTo("2643.55");
    }

    @Test
    void simulateReturnsCustomerNameAndConfiguredRate() {
        Simulation simulation = service.simulate(CUSTOMER_ID, AMOUNT, 12);

        assertThat(simulation.customerName()).isEqualTo("Ana López");
        assertThat(simulation.annualRate()).isEqualByComparingTo("0.24");
        assertThat(simulation.monthlyPayment().scale()).isEqualTo(2);
    }

    @Test
    void translatesNotFoundIntoCustomerNotFound() {
        when(customersClient.findById(MISSING_CUSTOMER_ID)).thenThrow(clientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> service.simulate(MISSING_CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining(MISSING_CUSTOMER_ID.toString());
    }

    @Test
    void translatesConnectionFailureIntoCustomersUnavailable() {
        ResourceAccessException connectionRefused = new ResourceAccessException("Connection refused");
        when(customersClient.findById(CUSTOMER_ID)).thenThrow(connectionRefused);

        assertThatThrownBy(() -> service.simulate(CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(CustomersUnavailableException.class)
                .hasCause(connectionRefused);
    }

    @Test
    void translatesServerErrorIntoCustomersUnavailable() {
        when(customersClient.findById(CUSTOMER_ID)).thenThrow(HttpServerErrorException.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", new HttpHeaders(), new byte[0], null));

        assertThatThrownBy(() -> service.simulate(CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(CustomersUnavailableException.class)
                .hasCauseInstanceOf(HttpServerErrorException.class);
    }

    @Test
    void translatesNoAvailableInstancesIntoCustomersUnavailable() {
        when(customersClient.findById(CUSTOMER_ID))
                .thenThrow(new IllegalStateException("No instances available for customers"));

        assertThatThrownBy(() -> service.simulate(CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(CustomersUnavailableException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNotTranslateOtherClientErrors() {
        when(customersClient.findById(CUSTOMER_ID)).thenThrow(clientError(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.simulate(CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    private static HttpClientErrorException clientError(HttpStatus status) {
        return HttpClientErrorException.create(status, status.getReasonPhrase(), new HttpHeaders(), new byte[0], null);
    }
}
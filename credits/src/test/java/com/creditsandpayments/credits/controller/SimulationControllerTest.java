package com.creditsandpayments.credits.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.creditsandpayments.credits.service.Simulation;
import com.creditsandpayments.credits.service.SimulationService;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;

/**
 * Error contract of {@code POST /credits/simulations}.
 *
 * <p>Uses a standalone MockMvc: no application context, so no Config Server or Eureka.</p>
 */
class SimulationControllerTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final String VALID_REQUEST = """
            {"customerId": "%s", "amount": 100000, "termMonths": 12}""".formatted(CUSTOMER_ID);

    private SimulationService simulationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        simulationService = mock(SimulationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new SimulationController(simulationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returns200WithTheSimulation() throws Exception {
        when(simulationService.simulate(eq(CUSTOMER_ID), any(BigDecimal.class), eq(12))).thenReturn(new Simulation(
                CUSTOMER_ID, "Ana López", new BigDecimal("100000"), 12, new BigDecimal("0.24"), new BigDecimal("9455.96")));

        mockMvc.perform(post("/credits/simulations").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Ana López"))
                .andExpect(jsonPath("$.monthlyPayment").value(9455.96));
    }

    @Test
    void returns422WhenCustomerDoesNotExist() throws Exception {
        when(simulationService.simulate(eq(CUSTOMER_ID), any(BigDecimal.class), eq(12)))
                .thenThrow(new CustomerNotFoundException(CUSTOMER_ID));

        mockMvc.perform(post("/credits/simulations").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail", containsString(CUSTOMER_ID.toString())));
    }

    @Test
    void returns503WhenCustomersServiceIsUnavailable() throws Exception {
        when(simulationService.simulate(eq(CUSTOMER_ID), any(BigDecimal.class), eq(12)))
                .thenThrow(new CustomersUnavailableException("Customers service unavailable",
                        new ResourceAccessException("Connection refused")));

        mockMvc.perform(post("/credits/simulations").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void returns400WhenRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/credits/simulations").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "%s", "termMonths": 12}""".formatted(CUSTOMER_ID)))
                .andExpect(status().isBadRequest());
    }
}
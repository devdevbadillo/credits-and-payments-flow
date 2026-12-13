package com.creditsandpayments.credits.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.service.CreditApplicationService;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Contract of {@code POST /credits/applications} and {@code GET /credits/applications/{id}}.
 *
 * <p>Uses a standalone MockMvc: no application context, so no Config Server or Eureka.</p>
 */
class CreditApplicationControllerTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00.123456Z");
    private static final String VALID_REQUEST = """
            {"customerId": "%s", "amount": 100000.00, "termMonths": 12}""".formatted(CUSTOMER_ID);

    private CreditApplicationService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(CreditApplicationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CreditApplicationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void submitReturns201WithLocationAndVersionAsETag() throws Exception {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);
        when(service.submit(eq(CUSTOMER_ID), any(BigDecimal.class), eq(12))).thenReturn(application);

        mockMvc.perform(post("/credits/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/credits/applications/" + application.id())))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.version").doesNotExist());
    }

    @Test
    void submitReturns422WhenTheCustomerDoesNotExist() throws Exception {
        when(service.submit(eq(CUSTOMER_ID), any(BigDecimal.class), anyInt()))
                .thenThrow(new CustomerNotFoundException(CUSTOMER_ID));

        mockMvc.perform(post("/credits/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Customer not found with ID: " + CUSTOMER_ID));
    }

    @Test
    void submitReturns400WhenTheAmountHasMoreThanTwoDecimals() throws Exception {
        mockMvc.perform(post("/credits/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "%s", "amount": 100000.555, "termMonths": 12}""".formatted(CUSTOMER_ID)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void findByIdReturnsTheApplicationWithItsVersionAsETag() throws Exception {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);
        when(service.findById(application.id())).thenReturn(application);

        mockMvc.perform(get("/credits/applications/{id}", application.id()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID.toString()))
                .andExpect(jsonPath("$.termMonths").value(12));
    }

    @Test
    void findByIdReturns404WithProblemDetailWhenTheApplicationDoesNotExist() throws Exception {
        UUID missing = UUID.fromString("019b0a3c-9999-7a10-8b3d-4c5e6f708192");
        when(service.findById(missing)).thenThrow(new CreditApplicationNotFoundException(missing));

        mockMvc.perform(get("/credits/applications/{id}", missing))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Credit application not found with ID: " + missing));
    }
}

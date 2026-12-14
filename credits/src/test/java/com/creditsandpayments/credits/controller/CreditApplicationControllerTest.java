package com.creditsandpayments.credits.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.service.CreditApplicationService;
import com.creditsandpayments.credits.service.exception.ApplicationVersionMismatchException;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.InvalidStatusTransitionException;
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
 * HTTP contract of the credit application API: status codes, {@code ETag} and {@code If-Match}.
 *
 * <p>Uses a standalone MockMvc: no application context, so no Config Server or Eureka.</p>
 */
class CreditApplicationControllerTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final UUID APPLICATION_ID = UUID.fromString("019b1b2c-0000-7a10-8b3d-4c5e6f708192");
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
        when(service.findById(APPLICATION_ID)).thenReturn(stored(ApplicationStatus.UNDER_REVIEW, 1));

        mockMvc.perform(get("/credits/applications/{id}", APPLICATION_ID))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID.toString()))
                .andExpect(jsonPath("$.termMonths").value(12));
    }

    @Test
    void findByIdReturns404WithProblemDetailWhenTheApplicationDoesNotExist() throws Exception {
        when(service.findById(APPLICATION_ID)).thenThrow(new CreditApplicationNotFoundException(APPLICATION_ID));

        mockMvc.perform(get("/credits/applications/{id}", APPLICATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Credit application not found with ID: " + APPLICATION_ID));
    }

    @Test
    void approvePassesTheVersionFromIfMatchAndReturnsTheNewETag() throws Exception {
        when(service.approve(APPLICATION_ID, 1)).thenReturn(stored(ApplicationStatus.APPROVED, 2));

        mockMvc.perform(post("/credits/applications/{id}/approve", APPLICATION_ID)
                        .header(HttpHeaders.IF_MATCH, "\"1\""))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"2\""))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void approveReturns428WithoutIfMatch() throws Exception {
        mockMvc.perform(post("/credits/applications/{id}/approve", APPLICATION_ID))
                .andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.detail").value(endsWith("send the ETag you read")));

        verifyNoInteractions(service);
    }

    @Test
    void approveReturns412WhenIfMatchIsNotAVersion() throws Exception {
        mockMvc.perform(post("/credits/applications/{id}/approve", APPLICATION_ID)
                        .header(HttpHeaders.IF_MATCH, "*"))
                .andExpect(status().isPreconditionFailed());

        verifyNoInteractions(service);
    }

    @Test
    void approveReturns412WhenTheApplicationChanged() throws Exception {
        when(service.approve(APPLICATION_ID, 1)).thenThrow(new ApplicationVersionMismatchException(
                "Credit application " + APPLICATION_ID + " was modified: expected version 1, current version 2"));

        mockMvc.perform(post("/credits/applications/{id}/approve", APPLICATION_ID)
                        .header(HttpHeaders.IF_MATCH, "\"1\""))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.detail").value(endsWith("expected version 1, current version 2")));
    }

    @Test
    void approveReturns409WhenTheStateNoLongerAllowsIt() throws Exception {
        when(service.approve(APPLICATION_ID, 1)).thenThrow(new InvalidStatusTransitionException(
                "Credit application " + APPLICATION_ID + " is CANCELLED and cannot be approved"));

        mockMvc.perform(post("/credits/applications/{id}/approve", APPLICATION_ID)
                        .header(HttpHeaders.IF_MATCH, "\"1\""))
                .andExpect(status().isConflict());
    }

    @Test
    void updateTermsRequiresIfMatchAndReturnsTheNewETag() throws Exception {
        when(service.updateTerms(APPLICATION_ID, 1, new BigDecimal("300000.00"), 24))
                .thenReturn(stored(ApplicationStatus.UNDER_REVIEW, 2));

        mockMvc.perform(put("/credits/applications/{id}/terms", APPLICATION_ID)
                        .header(HttpHeaders.IF_MATCH, "\"1\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 300000.00, "termMonths": 24}"""))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"2\""));

        verify(service).updateTerms(APPLICATION_ID, 1, new BigDecimal("300000.00"), 24);
    }

    @Test
    void cancelNeedsNoIfMatch() throws Exception {
        when(service.cancel(APPLICATION_ID)).thenReturn(stored(ApplicationStatus.CANCELLED, 3));

        mockMvc.perform(post("/credits/applications/{id}/cancel", APPLICATION_ID))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"3\""))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private static CreditApplication stored(ApplicationStatus status, int version) {
        return new CreditApplication(APPLICATION_ID, CUSTOMER_ID, new BigDecimal("100000.00"), 12,
                status, version, NOW, NOW);
    }
}

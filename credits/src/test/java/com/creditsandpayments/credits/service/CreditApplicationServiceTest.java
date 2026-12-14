package com.creditsandpayments.credits.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.config.ClockConfig;
import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.repository.CreditApplicationRepository;
import com.creditsandpayments.credits.service.exception.ApplicationVersionMismatchException;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.InvalidStatusTransitionException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Business rules of {@link CreditApplicationService}, with the repository and the customer lookup mocked.
 * The repository answers how many rows a guarded update changed; the service explains a 0.
 */
class CreditApplicationServiceTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final UUID APPLICATION_ID = UUID.fromString("019b1b2c-0000-7a10-8b3d-4c5e6f708192");
    private static final BigDecimal AMOUNT = new BigDecimal("100000.00");
    /** Nanoseconds on purpose: the service must truncate them to what timestamptz stores. */
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00.123456789Z");
    private static final Instant NOW_IN_MICROS = Instant.parse("2026-12-13T19:00:00.123456Z");

    private CreditApplicationRepository repository;
    private CustomerLookup customerLookup;
    private CreditApplicationService service;

    @BeforeEach
    void setUp() {
        repository = mock(CreditApplicationRepository.class);
        customerLookup = mock(CustomerLookup.class);
        service = new CreditApplicationService(repository, customerLookup,
                Clock.fixed(NOW, ClockConfig.BUSINESS_ZONE));
    }

    @Test
    void submitSavesAnApplicationUnderReviewForAnExistingCustomer() {
        when(customerLookup.fetch(CUSTOMER_ID)).thenReturn(new CustomerDto(CUSTOMER_ID, "Ana López"));

        CreditApplication application = service.submit(CUSTOMER_ID, AMOUNT, 12);

        assertThat(application.customerId()).isEqualTo(CUSTOMER_ID);
        assertThat(application.amount()).isEqualByComparingTo(AMOUNT);
        assertThat(application.termMonths()).isEqualTo(12);
        assertThat(application.status()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
        assertThat(application.createdAt()).isEqualTo(NOW_IN_MICROS);
        verify(repository).save(application);
    }

    @Test
    void submitSavesNothingWhenTheCustomerDoesNotExist() {
        when(customerLookup.fetch(CUSTOMER_ID)).thenThrow(new CustomerNotFoundException(CUSTOMER_ID));

        assertThatThrownBy(() -> service.submit(CUSTOMER_ID, AMOUNT, 12))
                .isInstanceOf(CustomerNotFoundException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void findByIdReturnsTheStoredApplication() {
        CreditApplication stored = stored(ApplicationStatus.UNDER_REVIEW, 1);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored));

        assertThat(service.findById(APPLICATION_ID)).isEqualTo(stored);
    }

    @Test
    void findByIdThrowsWhenTheApplicationDoesNotExist() {
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(APPLICATION_ID))
                .isInstanceOf(CreditApplicationNotFoundException.class)
                .hasMessageContaining(APPLICATION_ID.toString());
    }

    @Test
    void approveReturnsTheApplicationReadAgainAfterTheUpdate() {
        when(repository.approve(APPLICATION_ID, 1, NOW_IN_MICROS)).thenReturn(1);
        CreditApplication approved = stored(ApplicationStatus.APPROVED, 2);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(approved));

        assertThat(service.approve(APPLICATION_ID, 1)).isEqualTo(approved);
    }

    @Test
    void approveIsAConflictWhenTheCustomerAlreadyCancelled() {
        when(repository.approve(eq(APPLICATION_ID), anyInt(), any())).thenReturn(0);
        // cancelling also increased the version: the state must be checked before the version
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.CANCELLED, 2)));

        assertThatThrownBy(() -> service.approve(APPLICATION_ID, 1))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("is CANCELLED and cannot be approved");
    }

    @Test
    void approveIsAConflictWhenAlreadyApprovedEvenWithTheCurrentVersion() {
        when(repository.approve(eq(APPLICATION_ID), anyInt(), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.APPROVED, 2)));

        assertThatThrownBy(() -> service.approve(APPLICATION_ID, 2))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void approveIsAVersionMismatchWhenTheApplicationChangedWhileUnderReview() {
        when(repository.approve(eq(APPLICATION_ID), anyInt(), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.UNDER_REVIEW, 2)));

        assertThatThrownBy(() -> service.approve(APPLICATION_ID, 1))
                .isInstanceOf(ApplicationVersionMismatchException.class)
                .hasMessageContaining("expected version 1, current version 2");
    }

    @Test
    void approveThrowsNotFoundWhenTheApplicationDoesNotExist() {
        when(repository.approve(eq(APPLICATION_ID), anyInt(), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.approve(APPLICATION_ID, 1))
                .isInstanceOf(CreditApplicationNotFoundException.class);
    }

    @Test
    void rejectIsAConflictWhenTheApplicationWasAlreadyDecided() {
        when(repository.reject(eq(APPLICATION_ID), anyInt(), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.APPROVED, 2)));

        assertThatThrownBy(() -> service.reject(APPLICATION_ID, 1))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("cannot be rejected");
    }

    @Test
    void updateTermsIsAVersionMismatchWhenTheApplicationChangedInBetween() {
        when(repository.updateTerms(eq(APPLICATION_ID), anyInt(), any(), anyInt(), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.UNDER_REVIEW, 3)));

        assertThatThrownBy(() -> service.updateTerms(APPLICATION_ID, 2, new BigDecimal("300000.00"), 24))
                .isInstanceOf(ApplicationVersionMismatchException.class);
    }

    @Test
    void cancelSucceedsAfterApproval() {
        when(repository.cancel(APPLICATION_ID, NOW_IN_MICROS)).thenReturn(1);
        CreditApplication cancelled = stored(ApplicationStatus.CANCELLED, 3);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(cancelled));

        assertThat(service.cancel(APPLICATION_ID)).isEqualTo(cancelled);
    }

    @Test
    void cancelIsAConflictWhenTheApplicationWasRejected() {
        when(repository.cancel(eq(APPLICATION_ID), any())).thenReturn(0);
        when(repository.findById(APPLICATION_ID)).thenReturn(Optional.of(stored(ApplicationStatus.REJECTED, 2)));

        assertThatThrownBy(() -> service.cancel(APPLICATION_ID))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("is REJECTED and cannot be cancelled");
    }

    private static CreditApplication stored(ApplicationStatus status, int version) {
        return new CreditApplication(APPLICATION_ID, CUSTOMER_ID, AMOUNT, 12, status, version,
                NOW_IN_MICROS, NOW_IN_MICROS);
    }
}

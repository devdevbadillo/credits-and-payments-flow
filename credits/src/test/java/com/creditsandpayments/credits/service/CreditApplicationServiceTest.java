package com.creditsandpayments.credits.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.config.ClockConfig;
import com.creditsandpayments.credits.model.ApplicationStatus;
import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.repository.CreditApplicationRepository;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Business rules of {@link CreditApplicationService}, with the repository and the customer lookup mocked.
 */
class CreditApplicationServiceTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final BigDecimal AMOUNT = new BigDecimal("100000.00");
    /** Nanoseconds on purpose: the service must truncate them to what timestamptz stores. */
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00.123456789Z");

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
        assertThat(application.createdAt()).isEqualTo(Instant.parse("2026-12-13T19:00:00.123456Z"));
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
        CreditApplication stored = CreditApplication.submit(CUSTOMER_ID, AMOUNT, 12, NOW);
        when(repository.findById(stored.id())).thenReturn(Optional.of(stored));

        assertThat(service.findById(stored.id())).isEqualTo(stored);
    }

    @Test
    void findByIdThrowsWhenTheApplicationDoesNotExist() {
        UUID missing = UUID.fromString("019b0a3c-9999-7a10-8b3d-4c5e6f708192");
        when(repository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(missing))
                .isInstanceOf(CreditApplicationNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }
}

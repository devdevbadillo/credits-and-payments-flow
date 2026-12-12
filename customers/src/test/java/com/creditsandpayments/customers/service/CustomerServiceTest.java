package com.creditsandpayments.customers.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.creditsandpayments.customers.config.ClockConfig;
import com.creditsandpayments.customers.config.OnboardingProperties;
import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.repository.CustomerRepository;
import com.creditsandpayments.customers.service.exception.CustomerNotFoundException;
import com.creditsandpayments.customers.service.exception.UnderageCustomerException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Business rules of {@link CustomerService}, with the repository mocked.
 */
class CustomerServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

    private CustomerRepository repository;
    private CustomerService service;

    @BeforeEach
    void setUp() {
        repository = mock(CustomerRepository.class);
        Clock fixedClock = Clock.fixed(
                TODAY.atStartOfDay(ClockConfig.BUSINESS_ZONE).toInstant(), ClockConfig.BUSINESS_ZONE);
        service = new CustomerService(repository, new OnboardingProperties(18), fixedClock);
    }

    @Test
    void createSavesAdultCustomerWithGeneratedId() {
        Customer customer = service.create("Mario Ruiz", LocalDate.of(2000, 1, 15));

        assertThat(customer.id()).isNotNull();
        assertThat(customer.fullName()).isEqualTo("Mario Ruiz");
        verify(repository).save(customer);
    }

    @Test
    void createAcceptsCustomerOnTheDayTheyReachMinimumAge() {
        Customer customer = service.create("Sofía Ortega", TODAY.minusYears(18));

        verify(repository).save(customer);
    }

    @Test
    void createRejectsCustomerOneDayBeforeReachingMinimumAgeAndSavesNothing() {
        assertThatThrownBy(() -> service.create("Diego Paz", TODAY.minusYears(18).plusDays(1)))
                .isInstanceOf(UnderageCustomerException.class)
                .hasMessageContaining("17 years old");

        verify(repository, never()).save(any());
    }

    @Test
    void createWithFirstAndLastNameSavesCustomerWithDerivedFullName() {
        Customer customer = service.create("Mario", "Ruiz Paz", LocalDate.of(2000, 1, 15));

        assertThat(customer.firstName()).isEqualTo("Mario");
        assertThat(customer.lastName()).isEqualTo("Ruiz Paz");
        assertThat(customer.fullName()).isEqualTo("Mario Ruiz Paz");
        verify(repository).save(customer);
    }

    @Test
    void createWithFirstAndLastNameAlsoAppliesMinimumAge() {
        assertThatThrownBy(() -> service.create("Diego", "Paz", TODAY.minusYears(18).plusDays(1)))
                .isInstanceOf(UnderageCustomerException.class)
                .hasMessageContaining("17 years old");

        verify(repository, never()).save(any());
    }

    @Test
    void findByIdReturnsStoredCustomer() {
        Customer stored = Customer.generate("Ana López", LocalDate.of(1990, 5, 12));
        when(repository.findById(stored.id())).thenReturn(Optional.of(stored));

        assertThat(service.findById(stored.id())).isEqualTo(stored);
    }

    @Test
    void findByIdThrowsWhenCustomerDoesNotExist() {
        UUID missing = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
        when(repository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(missing))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }
}

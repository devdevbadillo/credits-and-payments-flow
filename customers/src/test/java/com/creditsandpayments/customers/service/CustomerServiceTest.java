package com.creditsandpayments.customers.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.creditsandpayments.customers.config.OnboardingProperties;
import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.repository.InMemoryCustomerRepository;
import com.creditsandpayments.customers.service.exception.CustomerNotFoundException;
import com.creditsandpayments.customers.service.exception.UnderageCustomerException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CustomerServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

    private CustomerService service;

    @BeforeEach
    void setUp() {
        ZoneId zone = ZoneId.of("America/Mexico_City");
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(zone).toInstant(), zone);
        service = new CustomerService(new InMemoryCustomerRepository(), new OnboardingProperties(18), fixedClock);
    }

    @Test
    void createAssignsNextIdToAdultCustomer() {
        Customer customer = service.create("Mario Ruiz", LocalDate.of(2000, 1, 15));

        assertThat(customer.id()).isEqualTo(4L);
        assertThat(service.findById(4L).fullName()).isEqualTo("Mario Ruiz");
    }

    @Test
    void createAcceptsCustomerOnTheDayTheyReachMinimumAge() {
        Customer customer = service.create("Sofía Ortega", TODAY.minusYears(18));

        assertThat(customer.id()).isNotNull();
    }

    @Test
    void createRejectsCustomerOneDayBeforeReachingMinimumAge() {
        assertThatThrownBy(() -> service.create("Diego Paz", TODAY.minusYears(18).plusDays(1)))
                .isInstanceOf(UnderageCustomerException.class)
                .hasMessageContaining("17 years old");
    }

    @Test
    void findByIdReturnsSeededCustomer() {
        assertThat(service.findById(1L).fullName()).isEqualTo("Ana López");
    }

    @Test
    void findByIdThrowsWhenCustomerDoesNotExist() {
        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("99");
    }
}

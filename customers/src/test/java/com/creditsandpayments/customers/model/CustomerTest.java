package com.creditsandpayments.customers.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Identity assigned by {@link Customer#generate}.
 */
class CustomerTest {

    @Test
    void generateAssignsUuidVersion7() {
        Customer customer = Customer.generate("Ana López", LocalDate.of(1990, 5, 12));

        assertThat(customer.id().version()).isEqualTo(7);
    }

    @Test
    void generateAssignsDifferentIdsToEachCustomer() {
        Customer first = Customer.generate("Ana López", LocalDate.of(1990, 5, 12));
        Customer second = Customer.generate("Ana López", LocalDate.of(1990, 5, 12));

        assertThat(first.id()).isNotEqualTo(second.id());
    }
}

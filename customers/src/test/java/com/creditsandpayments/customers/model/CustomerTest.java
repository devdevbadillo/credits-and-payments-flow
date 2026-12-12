package com.creditsandpayments.customers.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Identity and name rules of {@link Customer}.
 */
class CustomerTest {

    private static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 12);

    @Test
    void generateAssignsUuidVersion7() {
        Customer customer = Customer.generate("Ana López", BIRTH_DATE);

        assertThat(customer.id().version()).isEqualTo(7);
    }

    @Test
    void generateAssignsDifferentIdsToEachCustomer() {
        Customer first = Customer.generate("Ana López", BIRTH_DATE);
        Customer second = Customer.generate("Ana López", BIRTH_DATE);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void generateWithFullNameLeavesFirstAndLastNameUnknown() {
        Customer customer = Customer.generate("Ana Sofía Ruiz Hernández", BIRTH_DATE);

        assertThat(customer.fullName()).isEqualTo("Ana Sofía Ruiz Hernández");
        assertThat(customer.firstName()).isNull();
        assertThat(customer.lastName()).isNull();
    }

    @Test
    void generateWithFirstAndLastNameDerivesFullName() {
        Customer customer = Customer.generate("Ana Sofía", "Ruiz Hernández", BIRTH_DATE);

        assertThat(customer.id().version()).isEqualTo(7);
        assertThat(customer.firstName()).isEqualTo("Ana Sofía");
        assertThat(customer.lastName()).isEqualTo("Ruiz Hernández");
        assertThat(customer.fullName()).isEqualTo("Ana Sofía Ruiz Hernández");
    }

    @Test
    void rejectsFirstNameWithoutLastName() {
        assertThatThrownBy(() -> new Customer(
                Customer.generate("Ana López", BIRTH_DATE).id(), "Ana López", "Ana", null, BIRTH_DATE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("both present or both absent");
    }
}

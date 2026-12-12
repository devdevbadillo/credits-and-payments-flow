package com.creditsandpayments.customers.controller.response;

import com.creditsandpayments.customers.model.Customer;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Customer representation exposed by the API.
 */
public record CustomerResponse(
        UUID id,
        String fullName,
        String firstName,
        String lastName,
        LocalDate birthDate
) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.id(), customer.fullName(), customer.firstName(), customer.lastName(), customer.birthDate());
    }
}

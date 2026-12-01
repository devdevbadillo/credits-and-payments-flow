package com.creditsandpayments.customers.controller.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

/**
 * Body of {@code POST /customers}.
 */
public record CreateCustomerRequest(
        @NotBlank String fullName,
        @NotNull @Past LocalDate birthDate) {
}

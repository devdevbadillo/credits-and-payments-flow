package com.creditsandpayments.customers.model;

import java.time.LocalDate;

/**
 * Individual borrower.
 */
public record Customer(Long id, String fullName, LocalDate birthDate) {
}

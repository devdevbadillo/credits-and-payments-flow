package com.creditsandpayments.credits.client.customers;

/**
 * Subset of the customers service response that this service needs.
 * Unknown fields are ignored on deserialization.
 */
public record CustomerDto(Long id, String fullName) {
}

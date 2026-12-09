package com.creditsandpayments.credits.client.customers;

import java.util.UUID;

/**
 * Subset of the customers service response that this service needs.
 * Unknown fields are ignored on deserialization.
 */
public record CustomerDto(UUID id, String fullName) {
}

package com.creditsandpayments.credits.service.exception;

import java.util.UUID;

/**
 * Thrown when the referenced customer does not exist.
 */
public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(UUID customerId) {
        super("Customer not found with ID: " + customerId);
    }
}

package com.creditsandpayments.credits.service.exception;

/**
 * Thrown when the referenced customer does not exist.
 */
public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(Long customerId) {
        super("Customer not found with ID: " + customerId);
    }
}

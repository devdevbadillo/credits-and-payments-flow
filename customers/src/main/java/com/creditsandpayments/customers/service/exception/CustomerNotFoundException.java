package com.creditsandpayments.customers.service.exception;

import java.util.UUID;

/**
 * Thrown when a customer id does not exist.
 */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(UUID id) {
        super("Customer " + id + " not found");
    }
}

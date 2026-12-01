package com.creditsandpayments.customers.service.exception;

/**
 * Thrown when a customer id does not exist.
 */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(Long id) {
        super("Customer " + id + " not found");
    }
}

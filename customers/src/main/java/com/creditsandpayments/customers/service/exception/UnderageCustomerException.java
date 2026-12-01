package com.creditsandpayments.customers.service.exception;

/**
 * Thrown when a customer is younger than the configured minimum age.
 */
public class UnderageCustomerException extends RuntimeException {

    public UnderageCustomerException(int age, int minimumAge) {
        super("Customer is " + age + " years old; minimum age is " + minimumAge);
    }
}

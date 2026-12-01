package com.creditsandpayments.credits.service.exception;

/**
 * Thrown when customer service is unavailable
 */
public class CustomersUnavailableException extends RuntimeException {
    public CustomersUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.creditsandpayments.credits.service.exception;

/**
 * Thrown when the version the client read is no longer the current one: the application
 * changed in between, and the client has to read it again before deciding.
 */
public class ApplicationVersionMismatchException extends RuntimeException {

    public ApplicationVersionMismatchException(String message) {
        super(message);
    }
}

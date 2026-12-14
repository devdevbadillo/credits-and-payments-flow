package com.creditsandpayments.credits.service.exception;

/**
 * Thrown when the application's current state does not allow the requested action,
 * for example approving an application the customer already cancelled.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}

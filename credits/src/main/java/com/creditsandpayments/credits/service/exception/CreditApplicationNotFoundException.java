package com.creditsandpayments.credits.service.exception;

import java.util.UUID;

/**
 * Thrown when the requested credit application does not exist.
 */
public class CreditApplicationNotFoundException extends RuntimeException {

    public CreditApplicationNotFoundException(UUID applicationId) {
        super("Credit application not found with ID: " + applicationId);
    }
}

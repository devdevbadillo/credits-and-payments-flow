package com.creditsandpayments.credits.controller;

import java.util.UUID;

/**
 * Thrown when a change that depends on what the client read arrives without {@code If-Match}.
 * Without it, the change would apply to whatever the current version is, unseen.
 */
public class MissingIfMatchException extends RuntimeException {

    public MissingIfMatchException(UUID applicationId) {
        super("If-Match is required to change credit application " + applicationId
                + ": send the ETag you read");
    }
}

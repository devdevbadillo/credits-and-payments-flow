package com.creditsandpayments.credits.controller.exception;

import java.util.UUID;

public class MissingIfMatchException extends RuntimeException {
    public MissingIfMatchException(UUID id) {
        super("If-Match header is required for credit application " + id);
    }
}

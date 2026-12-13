package com.creditsandpayments.credits.controller;

import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps business exceptions to RFC 9457 problem details (ADR-002).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CustomerNotFoundException.class)
    private ProblemDetail handleCustomerNotFoundException(CustomerNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), ex.getMessage());
    }

    @ExceptionHandler(CustomersUnavailableException.class)
    private ProblemDetail handleCustomersUnavailableException(CustomersUnavailableException ex) {
        log.error("Customers service unavailable", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(503), ex.getMessage());
    }

    @ExceptionHandler(CreditApplicationNotFoundException.class)
    private ProblemDetail handleCreditApplicationNotFoundException(CreditApplicationNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}

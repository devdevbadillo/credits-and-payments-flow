package com.creditsandpayments.customers.controller;

import com.creditsandpayments.customers.service.exception.CustomerNotFoundException;
import com.creditsandpayments.customers.service.exception.UnderageCustomerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps business exceptions to RFC 9457 problem details.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CustomerNotFoundException.class)
    public ProblemDetail handleCustomerNotFound(CustomerNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * 422: the request is well formed but breaks a business rule.
     */
    @ExceptionHandler(UnderageCustomerException.class)
    public ProblemDetail handleUnderageCustomer(UnderageCustomerException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), ex.getMessage());
    }
}

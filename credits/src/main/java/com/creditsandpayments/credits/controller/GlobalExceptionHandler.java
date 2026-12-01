package com.creditsandpayments.credits.controller;

import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import org.slf4j.Logger;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CustomerNotFoundException.class)
    private ProblemDetail handleCustomerNotFoundException(CustomerNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), ex.getMessage());
    }

    @ExceptionHandler(CustomersUnavailableException.class)
    private ProblemDetail handleCustomersUnavailableException(CustomersUnavailableException ex) {
        log.error("Customers service unavailable", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(503), ex.getMessage());
    }
}

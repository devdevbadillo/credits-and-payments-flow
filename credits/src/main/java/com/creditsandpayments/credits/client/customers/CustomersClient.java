package com.creditsandpayments.credits.client.customers;

import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/**
 * HTTP interface to the customers service. The implementation is generated
 * in {@link CustomersClientConfig}.
 */
public interface CustomersClient {

    /** Header with the port of the customers instance that served the request. */
    String INSTANCE_HEADER = "X-Instance";

    /** Header that carries the version of the customers API contract a request expects. */
    String API_VERSION_HEADER = "API-Version";

    /**
     * Version 1 of the contract: its {@code fullName} is all this service needs.
     */
    @GetExchange(url = "/customers/{id}", version = "1")
    ResponseEntity<CustomerDto> findById(@PathVariable UUID id);
}

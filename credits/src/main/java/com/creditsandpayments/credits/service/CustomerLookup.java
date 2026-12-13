package com.creditsandpayments.credits.service;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.client.customers.CustomersClient;
import com.creditsandpayments.credits.service.exception.CustomerNotFoundException;
import com.creditsandpayments.credits.service.exception.CustomersUnavailableException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Fetches a customer from the customers service and translates its failures into this
 * service's exceptions (ADR-002). Shared by every use case that needs an existing customer.
 */
@Component
public class CustomerLookup {

    private static final Logger log = LoggerFactory.getLogger(CustomerLookup.class);

    private final CustomersClient customersClient;

    public CustomerLookup(CustomersClient customersClient) {
        this.customersClient = customersClient;
    }

    /**
     * @throws CustomerNotFoundException     if the customer does not exist
     * @throws CustomersUnavailableException if the customers service cannot answer
     */
    public CustomerDto fetch(UUID customerId) {
        try {
            ResponseEntity<CustomerDto> response = customersClient.findById(customerId);
            log.info("Customer {} served by instance {}", customerId,
                    response.getHeaders().getFirst(CustomersClient.INSTANCE_HEADER));
            return response.getBody();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new CustomerNotFoundException(customerId);
        } catch (HttpServerErrorException | ResourceAccessException | IllegalStateException ex) {
            // IllegalStateException: thrown by the load balancer when no instance is available;
            // safe here because the try only wraps the client call
            throw new CustomersUnavailableException("Customers service unavailable", ex);
        }
    }
}

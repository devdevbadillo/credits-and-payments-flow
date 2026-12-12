package com.creditsandpayments.customers.controller;

import com.creditsandpayments.customers.controller.request.CreateCustomerRequestV1;
import com.creditsandpayments.customers.controller.request.CreateCustomerRequestV2;
import com.creditsandpayments.customers.controller.response.CustomerResponse;
import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.service.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Customer REST API.
 *
 * <p>Every response carries the {@value #INSTANCE_HEADER} header with the port
 * of the instance that served it, to make load balancing visible.</p>
 */
@RestController
@RequestMapping("/customers")
public class CustomerController {

    public static final String INSTANCE_HEADER = "X-Instance";

    private final CustomerService customerService;
    private final String instancePort;

    public CustomerController(CustomerService customerService,
                              @Value("${server.port}") String instancePort) {
        this.customerService = customerService;
        this.instancePort = instancePort;
    }

    @PostMapping(version = "1")
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequestV1 request) {
        Customer customer = customerService.create(request.fullName(), request.birthDate());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(customer.id())
                .toUri();
        return ResponseEntity.created(location)
                .header(INSTANCE_HEADER, instancePort)
                .body(CustomerResponse.from(customer));
    }

    @PostMapping(version = "2")
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequestV2 request) {
        Customer customer = customerService.create(request.firstName(), request.lastName(), request.birthDate());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(customer.id())
                .toUri();
        return ResponseEntity.created(location)
                .header(INSTANCE_HEADER, instancePort)
                .body(CustomerResponse.from(customer));
    }

    @GetMapping(value = "/{id}", version = "1+")
    public ResponseEntity<CustomerResponse> findById(@PathVariable UUID id) {
        Customer customer = customerService.findById(id);
        return ResponseEntity.ok()
                .header(INSTANCE_HEADER, instancePort)
                .body(CustomerResponse.from(customer));
    }
}

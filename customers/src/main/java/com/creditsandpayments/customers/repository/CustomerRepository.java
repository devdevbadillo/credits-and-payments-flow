package com.creditsandpayments.customers.repository;

import com.creditsandpayments.customers.model.Customer;
import java.util.Optional;
import java.util.UUID;

/**
 * Customer persistence boundary.
 */
public interface CustomerRepository {

    /**
     * Stores a new customer. The id is already assigned by {@link Customer#generate}.
     */
    void save(Customer customer);

    Optional<Customer> findById(UUID id);
}

package com.creditsandpayments.customers.repository;

import com.creditsandpayments.customers.model.Customer;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Customer persistence boundary. Kept as an interface so a database-backed
 * implementation can replace the in-memory one.
 */
public interface CustomerRepository {

    /**
     * Stores a new customer and assigns its id.
     */
    Customer save(String fullName, LocalDate birthDate);

    Optional<Customer> findById(Long id);
}

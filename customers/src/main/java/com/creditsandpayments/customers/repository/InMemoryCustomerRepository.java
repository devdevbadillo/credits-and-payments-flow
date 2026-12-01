package com.creditsandpayments.customers.repository;

import com.creditsandpayments.customers.model.Customer;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * In-memory repository seeded with three customers (ids 1 to 3).
 *
 * <p>Each instance keeps its own data: customers created afterwards exist only
 * in the instance that received them.</p>
 */
@Repository
public class InMemoryCustomerRepository implements CustomerRepository {

    private final Map<Long, Customer> customers = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public InMemoryCustomerRepository() {
        save("Ana López", LocalDate.of(1990, 5, 12));
        save("Carlos Méndez", LocalDate.of(1985, 11, 3));
        save("Lucía Hernández", LocalDate.of(2001, 2, 20));
    }

    @Override
    public Customer save(String fullName, LocalDate birthDate) {
        Long id = sequence.incrementAndGet();
        Customer customer = new Customer(id, fullName, birthDate);
        customers.put(id, customer);
        return customer;
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return Optional.ofNullable(customers.get(id));
    }
}

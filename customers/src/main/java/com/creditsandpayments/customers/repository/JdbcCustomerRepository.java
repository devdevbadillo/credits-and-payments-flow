package com.creditsandpayments.customers.repository;

import com.creditsandpayments.customers.model.Customer;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Customer repository backed by the service's own PostgreSQL database, with plain SQL.
 */
@Repository
public class JdbcCustomerRepository implements CustomerRepository {

    private final JdbcClient jdbcClient;

    JdbcCustomerRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void save(Customer customer) {
        jdbcClient.sql("""
                        INSERT INTO customers (id, full_name, first_name, last_name, birth_date)
                        VALUES (:id, :fullName, :firstName, :lastName, :birthDate)
                        """)
                .param("id", customer.id())
                .param("fullName", customer.fullName())
                .param("firstName", customer.firstName())
                .param("lastName", customer.lastName())
                .param("birthDate", customer.birthDate())
                .update();
    }

    @Override
    public Optional<Customer> findById(UUID id) {
        return jdbcClient.sql("""
                        SELECT id, full_name, first_name, last_name, birth_date
                        FROM customers
                        WHERE id = :id
                        """)
                .param("id", id)
                .query(rs -> {
                    if (rs.next()) {
                        return Optional.of(new Customer(
                                rs.getObject("id", UUID.class),
                                rs.getString("full_name"),
                                rs.getString("first_name"),
                                rs.getString("last_name"),
                                rs.getObject("birth_date", LocalDate.class)));
                    }
                    return Optional.empty();
                });
    }
}

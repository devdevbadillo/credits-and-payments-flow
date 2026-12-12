package com.creditsandpayments.customers.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.creditsandpayments.customers.model.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@JdbcTest(properties = "spring.cloud.config.enabled=false")
@Import(JdbcCustomerRepository.class)
@Testcontainers
class JdbcCustomerRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Autowired
    JdbcCustomerRepository repository;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void shouldSaveAndFindCustomerById() {
        Customer customer = Customer.generate("Ana López", LocalDate.of(1990, 5, 15));
        repository.save(customer);

        assertThat(repository.findById(customer.id())).contains(customer);
    }

    @Test
    void shouldSaveAndFindCustomerWithFirstAndLastName() {
        Customer customer = Customer.generate("Ana Sofía", "Ruiz Hernández", LocalDate.of(1990, 5, 15));
        repository.save(customer);

        assertThat(repository.findById(customer.id())).contains(customer);
    }

    @Test
    void shouldReturnEmptyWhenCustomerIdDoesNotExist() {
        Optional<Customer> found = repository.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    /**
     * The table enforces the same rule as {@link Customer}, even for writes that bypass the model.
     */
    @Test
    void databaseRejectsFirstNameWithoutLastName() {
        UUID id = Customer.generate("Ana López", LocalDate.of(1990, 5, 15)).id();

        assertThatThrownBy(() -> jdbcClient.sql("""
                        INSERT INTO customers (id, full_name, first_name, birth_date)
                        VALUES (:id, 'Ana López', 'Ana', DATE '1990-05-15')
                        """)
                .param("id", id)
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customers_split_name_complete");
    }
}

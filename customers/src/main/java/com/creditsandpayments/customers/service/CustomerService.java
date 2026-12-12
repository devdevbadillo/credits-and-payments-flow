package com.creditsandpayments.customers.service;

import com.creditsandpayments.customers.config.OnboardingProperties;
import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.repository.CustomerRepository;
import com.creditsandpayments.customers.service.exception.CustomerNotFoundException;
import com.creditsandpayments.customers.service.exception.UnderageCustomerException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Customer onboarding and lookup.
 */
@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final OnboardingProperties onboardingProperties;
    private final Clock clock;

    public CustomerService(CustomerRepository repository,
                           OnboardingProperties onboardingProperties,
                           Clock clock) {
        this.repository = repository;
        this.onboardingProperties = onboardingProperties;
        this.clock = clock;
    }

    /**
     * Onboards a customer known only by the full name.
     *
     * @throws UnderageCustomerException if the customer is younger than the minimum age
     */
    public Customer create(String fullName, LocalDate birthDate) {
        requireMinimumAge(birthDate);
        return save(Customer.generate(fullName, birthDate));
    }

    /**
     * Onboards a customer with first and last name.
     *
     * @throws UnderageCustomerException if the customer is younger than the minimum age
     */
    public Customer create(String firstName, String lastName, LocalDate birthDate) {
        requireMinimumAge(birthDate);
        return save(Customer.generate(firstName, lastName, birthDate));
    }

    /**
     * @throws CustomerNotFoundException if the customer does not exist
     */
    public Customer findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    private void requireMinimumAge(LocalDate birthDate) {
        int age = Period.between(birthDate, LocalDate.now(clock)).getYears();
        int minimumAge = onboardingProperties.minimumAge();
        if (age < minimumAge) {
            throw new UnderageCustomerException(age, minimumAge);
        }
    }

    private Customer save(Customer customer) {
        repository.save(customer);
        return customer;
    }
}

package com.creditsandpayments.customers.service;

import com.creditsandpayments.customers.config.OnboardingProperties;
import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.repository.CustomerRepository;
import com.creditsandpayments.customers.service.exception.CustomerNotFoundException;
import com.creditsandpayments.customers.service.exception.UnderageCustomerException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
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
     * Onboards a customer who meets the minimum age.
     *
     * @throws UnderageCustomerException if the customer is younger than the minimum age
     */
    public Customer create(String fullName, LocalDate birthDate) {
        int age = Period.between(birthDate, LocalDate.now(clock)).getYears();
        int minimumAge = onboardingProperties.minimumAge();
        if (age < minimumAge) {
            throw new UnderageCustomerException(age, minimumAge);
        }
        return repository.save(fullName, birthDate);
    }

    /**
     * @throws CustomerNotFoundException if the customer does not exist in this instance
     */
    public Customer findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }
}

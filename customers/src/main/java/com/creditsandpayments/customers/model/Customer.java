package com.creditsandpayments.customers.model;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.NoArgGenerator;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Individual borrower. Its identity is a UUID v7 assigned when the customer is created (ADR-006).
 *
 * <p>The full name is always known. First and last name are known only when the customer
 * provided them separately: the system never splits a full name, because the split cannot
 * be derived reliably. They are either both present or both {@code null}.</p>
 */
public record Customer(UUID id, String fullName, String firstName, String lastName, LocalDate birthDate) {

    /**
     * One shared generator: within the same millisecond it keeps the ids increasing,
     * which a new generator per call cannot guarantee.
     */
    private static final NoArgGenerator ID_GENERATOR = Generators.timeBasedEpochGenerator();

    public Customer {
        if ((firstName == null) != (lastName == null)) {
            throw new IllegalArgumentException("firstName and lastName must be both present or both absent");
        }
    }

    /**
     * Creates a new customer known only by the full name: first and last name stay unknown.
     */
    public static Customer generate(String fullName, LocalDate birthDate) {
        return new Customer(ID_GENERATOR.generate(), fullName, null, null, birthDate);
    }

    /**
     * Creates a new customer with first and last name; the full name is derived from them.
     */
    public static Customer generate(String firstName, String lastName, LocalDate birthDate) {
        return new Customer(ID_GENERATOR.generate(), firstName + " " + lastName, firstName, lastName, birthDate);
    }
}

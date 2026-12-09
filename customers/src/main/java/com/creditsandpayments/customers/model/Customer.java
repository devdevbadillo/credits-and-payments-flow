package com.creditsandpayments.customers.model;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.NoArgGenerator;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Individual borrower. Its identity is a UUID v7 assigned when the customer is created (ADR-006).
 */
public record Customer(UUID id, String fullName, LocalDate birthDate) {

    /**
     * One shared generator: within the same millisecond it keeps the ids increasing,
     * which a new generator per call cannot guarantee.
     */
    private static final NoArgGenerator ID_GENERATOR = Generators.timeBasedEpochGenerator();

    /**
     * Creates a new customer with a freshly generated id.
     */
    public static Customer generate(String fullName, LocalDate birthDate) {
        return new Customer(ID_GENERATOR.generate(), fullName, birthDate);
    }
}

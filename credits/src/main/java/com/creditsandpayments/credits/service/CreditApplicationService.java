package com.creditsandpayments.credits.service;

import com.creditsandpayments.credits.model.CreditApplication;
import com.creditsandpayments.credits.repository.CreditApplicationRepository;
import com.creditsandpayments.credits.service.exception.CreditApplicationNotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Submission and lookup of credit applications.
 */
@Service
public class CreditApplicationService {

    private final CreditApplicationRepository repository;
    private final CustomerLookup customerLookup;
    private final Clock clock;

    public CreditApplicationService(CreditApplicationRepository repository,
                                    CustomerLookup customerLookup,
                                    Clock clock) {
        this.repository = repository;
        this.customerLookup = customerLookup;
        this.clock = clock;
    }

    /**
     * Submits an application for an existing customer; it starts under review.
     *
     * @throws com.creditsandpayments.credits.service.exception.CustomerNotFoundException     if the customer does not exist
     * @throws com.creditsandpayments.credits.service.exception.CustomersUnavailableException if the customers service cannot answer
     */
    public CreditApplication submit(UUID customerId, BigDecimal amount, int termMonths) {
        customerLookup.fetch(customerId);
        CreditApplication application = CreditApplication.submit(customerId, amount, termMonths, now());
        repository.save(application);
        return application;
    }

    /**
     * @throws CreditApplicationNotFoundException if the application does not exist
     */
    public CreditApplication findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new CreditApplicationNotFoundException(id));
    }

    /**
     * Current instant at the precision {@code timestamptz} stores (microseconds), so what is
     * returned matches what is read back later.
     */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}

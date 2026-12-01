package com.creditsandpayments.customers.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Onboarding rules provided by the Config Server.
 *
 * <p>Validated at startup: the service fails fast if a rule is missing.</p>
 *
 * @param minimumAge minimum age, in years, to onboard a customer
 */
@Validated
@ConfigurationProperties(prefix = "customers.onboarding")
public record OnboardingProperties(@NotNull @Min(0) Integer minimumAge) {
}

package com.creditsandpayments.credits.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Simulation parameters provided by the Config Server.
 *
 * @param annualRate nominal annual interest rate, e.g. {@code 0.24} for 24%
 */
@Validated
@ConfigurationProperties(prefix = "credits.simulation")
public record SimulationProperties(@NotNull @Positive BigDecimal annualRate) {
}

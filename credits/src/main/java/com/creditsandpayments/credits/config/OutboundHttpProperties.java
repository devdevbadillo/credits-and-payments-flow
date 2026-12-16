package com.creditsandpayments.credits.config;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Outbound HTTP parameters provided by the Config Server.
 *
 * @param connectionRequestTimeout how long a call waits for a free pooled connection;
 *                                 must be positive, zero means forever
 */
@Validated
@ConfigurationProperties(prefix = "credits.outbound-http")
public record OutboundHttpProperties(
        @NotNull  @DurationMin(millis = 1) Duration connectionRequestTimeout
) {
}

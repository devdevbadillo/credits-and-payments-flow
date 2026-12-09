package com.creditsandpayments.customers.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes the clock as a bean so tests can replace it with a fixed one.
 *
 * <p>Business dates (such as a customer's age) are computed in the business time zone,
 * never in the server's default zone, which is UTC inside the containers (ADR-006).</p>
 */
@Configuration
public class ClockConfig {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

    @Bean
    public Clock clock() {
        return Clock.system(BUSINESS_ZONE);
    }
}

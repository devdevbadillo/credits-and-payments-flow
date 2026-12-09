package com.creditsandpayments.customers.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/**
 * Guards against computing business dates in the server's default zone (UTC in containers).
 */
class ClockConfigTest {

    @Test
    void clockUsesTheBusinessZone() {
        assertThat(new ClockConfig().clock().getZone()).isEqualTo(ZoneId.of("America/Mexico_City"));
    }
}

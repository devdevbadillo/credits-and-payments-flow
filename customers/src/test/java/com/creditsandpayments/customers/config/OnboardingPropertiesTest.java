package com.creditsandpayments.customers.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Binds {@link OnboardingProperties} in a minimal context, without Config Server or Eureka.
 */
class OnboardingPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Test
    void bindsMinimumAgeWhenConfigured() {
        contextRunner
                .withPropertyValues("customers.onboarding.minimum-age=18")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(OnboardingProperties.class).minimumAge()).isEqualTo(18);
                });
    }

    @Test
    void failsToStartWhenMinimumAgeIsMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasStackTraceContaining("minimumAge");
        });
    }

    @Configuration
    @EnableConfigurationProperties(OnboardingProperties.class)
    static class TestConfig {
    }
}

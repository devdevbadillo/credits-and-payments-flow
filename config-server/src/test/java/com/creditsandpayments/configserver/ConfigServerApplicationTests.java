package com.creditsandpayments.configserver;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Smoke test: property source precedence for a profile and basic endpoint routing.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class ConfigServerApplicationTests {

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void profileSpecificFileTakesPrecedence() {
        restTestClient.get().uri("/credits/dev")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("credits")
                .jsonPath("$.propertySources[0].name").value(name ->
                        assertThat(name.toString()).endsWith("credits-dev.yml"));
    }

    @Test
    void applicationWithoutProfileIsNotRouted() {
        restTestClient.get().uri("/credits")
                .exchange()
                .expectStatus().isNotFound();
    }
}

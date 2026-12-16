package com.creditsandpayments.credits.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.apache.hc.core5.http.ConnectionRequestTimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.web.client.RestClient;

/**
 * Checks that the outbound timeouts really reach the builder that calls other services,
 * using a server that accepts connections but never answers (a hung dependency).
 *
 * <p>Only the HTTP client auto-configuration is loaded: no load balancer, so the
 * {@link LoadBalanced} builder calls the local address as is. The timeouts come from
 * {@code src/test/resources/application.yaml}.</p>
 */
@SpringBootTest(classes = HttpClientConfig.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ImportAutoConfiguration({
        HttpClientAutoConfiguration.class,
        ImperativeHttpClientAutoConfiguration.class,
        RestClientAutoConfiguration.class})
@EnableConfigurationProperties(OutboundHttpProperties.class)
@Timeout(10) // without working timeouts these calls would hang forever: fail instead
class HttpClientTimeoutsTest {

    private static final int CONCURRENT_CALLS = 10;

    @Autowired
    @LoadBalanced
    private RestClient.Builder loadBalancedBuilder;

    private ServerSocket hungServer;

    @BeforeEach
    void openHungServer() throws IOException {
        // The OS completes the TCP handshake (backlog), but nobody ever reads or writes:
        // "picks up the phone but never answers", like a paused container.
        hungServer = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    }

    @AfterEach
    void closeHungServer() throws IOException {
        hungServer.close();
    }

    @Test
    void hungDependencyFailsAfterTheReadTimeout() {
        RestClient client = loadBalancedBuilder.build();

        long start = System.nanoTime();
        assertThatThrownBy(() -> client.get().uri(url()).retrieve().toBodilessEntity())
                .hasRootCauseInstanceOf(SocketTimeoutException.class);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(elapsed).isBetween(Duration.ofMillis(1_900), Duration.ofSeconds(4));
    }

    @Test
    void callsBeyondThePoolFailAfterTheConnectionRequestTimeout() {
        RestClient client = loadBalancedBuilder.build();

        List<Future<Outcome>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < CONCURRENT_CALLS; i++) {
                futures.add(executor.submit(() -> call(client)));
            }
        } // close() waits for every call to finish
        List<Outcome> outcomes = futures.stream().map(Future::resultNow).toList();

        // Calls that got a pooled connection hang until the read timeout (~2 s)...
        List<Outcome> readTimeouts = outcomes.stream()
                .filter(outcome -> outcome.rootCause() instanceof SocketTimeoutException)
                .toList();
        // ...the rest waited in line for a free connection and gave up after ~500 ms.
        List<Outcome> poolTimeouts = outcomes.stream()
                .filter(outcome -> outcome.rootCause() instanceof ConnectionRequestTimeoutException)
                .toList();

        assertThat(readTimeouts).isNotEmpty()
                .allSatisfy(outcome -> assertThat(outcome.elapsed()).isGreaterThanOrEqualTo(Duration.ofMillis(1_900)));
        assertThat(poolTimeouts).isNotEmpty()
                .allSatisfy(outcome -> assertThat(outcome.elapsed()).isLessThan(Duration.ofMillis(1_500)));
        assertThat(readTimeouts.size() + poolTimeouts.size()).isEqualTo(CONCURRENT_CALLS);
    }

    private Outcome call(RestClient client) {
        long start = System.nanoTime();
        Throwable failure = null;
        try {
            client.get().uri(url()).retrieve().toBodilessEntity();
        } catch (RuntimeException ex) {
            failure = ex;
        }
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
        Throwable rootCause = (failure != null) ? NestedExceptionUtils.getMostSpecificCause(failure) : null;
        return new Outcome(rootCause, elapsed);
    }

    private String url() {
        return "http://127.0.0.1:" + hungServer.getLocalPort() + "/customers/any";
    }

    private record Outcome(Throwable rootCause, Duration elapsed) {
    }
}
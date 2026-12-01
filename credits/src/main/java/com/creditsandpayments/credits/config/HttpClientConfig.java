package com.creditsandpayments.credits.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

/**
 * HTTP client builders.
 *
 * <p>The primary builder is plain: infrastructure such as the Eureka client
 * injects it to call real hosts. Service-to-service clients must ask for the
 * {@link LoadBalanced} one explicitly, so hosts are resolved as service names.</p>
 */
@Configuration
public class HttpClientConfig {

    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}

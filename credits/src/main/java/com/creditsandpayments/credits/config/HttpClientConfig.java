package com.creditsandpayments.credits.config;

import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

import java.util.concurrent.TimeUnit;

/**
 * HTTP client builders.
 *
 * <p>The primary builder is plain: infrastructure such as the Eureka client
 * injects it to call real hosts. Service-to-service clients must ask for the
 * {@link LoadBalanced} one explicitly, so hosts are resolved as service names.</p>
 *
 * <p>Both builders go through Boot's {@link RestClientBuilderConfigurer},
 * so the {@code spring.http.clients.*} timeouts apply to them.
 * The wait for a pooled connection has no Boot property and comes from {@link OutboundHttpProperties}.</p>
 */
@Configuration
public class HttpClientConfig {

    @Bean
    @Primary
    public RestClient.Builder restClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    public ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder> clientHttpRequestFactoryBuilderCustomizer(OutboundHttpProperties outboundHttpProperties) {
        return builder -> builder.
                                    withDefaultRequestConfigCustomizer(config ->
                                    config.setConnectionRequestTimeout(outboundHttpProperties.connectionRequestTimeout().toMillis(), TimeUnit.MILLISECONDS));
    }
}

package com.creditsandpayments.credits.client.customers;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/**
 * Builds the {@link CustomersClient} proxy on top of a load-balanced
 * {@link RestClient}: {@code customers} in the base URL is a Eureka service name.
 */
@Configuration
public class CustomersClientConfig {

    @Bean
    public CustomersClient customersClient(@LoadBalanced RestClient.Builder builder) {
        RestClient restClient = builder.baseUrl("http://customers").build();
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();
        return factory.createClient(CustomersClient.class);
    }
}

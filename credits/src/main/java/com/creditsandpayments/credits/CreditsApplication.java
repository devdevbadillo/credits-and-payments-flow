package com.creditsandpayments.credits;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Credits service: credit origination, starting with loan simulation.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CreditsApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditsApplication.class, args);
    }
}

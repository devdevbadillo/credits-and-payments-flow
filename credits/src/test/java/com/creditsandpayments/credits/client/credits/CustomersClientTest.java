package com.creditsandpayments.credits.client.credits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;

import com.creditsandpayments.credits.client.customers.CustomerDto;
import com.creditsandpayments.credits.client.customers.CustomersClient;
import com.creditsandpayments.credits.client.customers.CustomersClientConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Contract of {@link CustomersClient} with the customers API, against a mocked server; no Spring context.
 */
class CustomersClientTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");

    @Test
    void findByIdRequestsVersion1AndIgnoresFieldsItDoesNotUse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CustomersClient client = new CustomersClientConfig().customersClient(builder);

        server.expect(requestTo("http://customers/customers/" + CUSTOMER_ID))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(CustomersClient.API_VERSION_HEADER, "1"))
                .andRespond(withSuccess("""
                        {
                          "id": "%s",
                          "fullName": "Juan Pérez López",
                          "firstName": null,
                          "lastName": null,
                          "birthDate": "1990-05-14"
                        }
                        """.formatted(CUSTOMER_ID), MediaType.APPLICATION_JSON));

        ResponseEntity<CustomerDto> response = client.findById(CUSTOMER_ID);

        assertThat(response.getBody()).isEqualTo(new CustomerDto(CUSTOMER_ID, "Juan Pérez López"));
        server.verify();
    }
}

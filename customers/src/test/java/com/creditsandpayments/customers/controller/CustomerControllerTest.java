package com.creditsandpayments.customers.controller;

import com.creditsandpayments.customers.model.Customer;
import com.creditsandpayments.customers.service.CustomerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
@TestPropertySource(properties = "server.port=8081")
class CustomerControllerTest {

    private static final String VERSION_HEADER = "API-Version";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CustomerService customerService;


    @Test
    void createCustomerV1_validPayload_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        LocalDate birthDate = LocalDate.of(1992, 5, 14);
        given(customerService.create("Ana López", birthDate)).willReturn(sampleCustomer(id));

        String body = objectMapper.writeValueAsString(new CreatePayloadV1("Ana López", birthDate));

        mockMvc.perform(post("/customers")
                        .header(VERSION_HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string(CustomerController.INSTANCE_HEADER, "8081"))
                .andExpect(header().exists("Location"));

        verify(customerService).create("Ana López", birthDate);
    }

    @Test
    void createCustomerV2_validPayload_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        LocalDate birthDate = LocalDate.of(1990, 8, 22);
        given(customerService.create("Carlos", "Ruiz", birthDate)).willReturn(sampleCustomer(id));

        String body = objectMapper.writeValueAsString(
                new CreatePayloadV2("Carlos", "Ruiz", birthDate)
        );

        mockMvc.perform(post("/customers")
                        .header(VERSION_HEADER, "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string(CustomerController.INSTANCE_HEADER, "8081"))
                .andExpect(header().exists("Location"));

        verify(customerService).create("Carlos", "Ruiz", birthDate);
    }

    @Test
    void createCustomerV2_onlyFullName_returns400() throws Exception {
        String invalidPayload = """
                {
                  "fullName": "Test",
                  "birthDate":"2000-01-01"
                }
                """;

        mockMvc.perform(post("/customers")
                        .header(VERSION_HEADER, "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).create(any(String.class), any(String.class), any(LocalDate.class));
        verify(customerService, never()).create(any(String.class), any(LocalDate.class));
    }
    @Test
    void findById_withoutVersionHeader_usesV1AndReturnsFullName() throws Exception {
        UUID id = UUID.randomUUID();
        given(customerService.findById(id)).willReturn(
                new Customer(id, "Juan Pérez López", null, null, LocalDate.of(1990, 5, 14)));

        mockMvc.perform(get("/customers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Juan Pérez López"))
                .andExpect(jsonPath("$.firstName").isEmpty())
                .andExpect(jsonPath("$.lastName").isEmpty());
    }

    private Customer sampleCustomer(UUID id) {
        return new Customer(
                id,
                "Ana López",
                "Ana",
                "López",
                LocalDate.of(1992, 5, 14)
        );
    }

    private record CreatePayloadV1(String fullName, LocalDate birthDate) {}

    private record CreatePayloadV2(String firstName, String lastName, LocalDate birthDate) {}
}
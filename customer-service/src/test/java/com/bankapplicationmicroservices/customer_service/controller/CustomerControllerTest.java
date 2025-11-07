package com.bankapplicationmicroservices.customer_service.controller;

import com.bankapplicationmicroservices.customer_service.dto.CustomerDto;
import com.bankapplicationmicroservices.customer_service.service.CustomerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @InjectMocks
    private CustomerService customerService;

    private CustomerDto sampleCustomer;

    @BeforeEach
    void setup() {
        sampleCustomer = new CustomerDto();
        sampleCustomer.setCustomerId(1L);
        sampleCustomer.setUsername("Surya");
        sampleCustomer.setPan("RTQPS7399A");
        sampleCustomer.setEmail("surya@example.com");
        sampleCustomer.setPhone("9999999999");
    }

    // ---------------------------------------------------------------
    @Test
    @Order(1)
    void testCreateCustomer() throws Exception {
        when(customerService.createCustomer(any())).thenReturn(sampleCustomer);

        mockMvc.perform(post("/customers/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleCustomer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1L))
                .andExpect(jsonPath("$.username").value("Surya"))
                .andExpect(jsonPath("$.pan").value("RTQPS7399A"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(2)
    void testGetCustomerById() throws Exception {
        when(customerService.getCustomerById(1L)).thenReturn(sampleCustomer);

        mockMvc.perform(get("/customers/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1L))
                .andExpect(jsonPath("$.username").value("Surya"))
                .andExpect(jsonPath("$.pan").value("RTQPS7399A"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(3)
    void testGetAllCustomers() throws Exception {
        when(customerService.getAllCustomers()).thenReturn(List.of(sampleCustomer));

        mockMvc.perform(get("/customers/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("Surya"))
                .andExpect(jsonPath("$[0].pan").value("RTQPS7399A"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(4)
    void testUpdateCustomer() throws Exception {
        sampleCustomer.setUsername("UpdatedName");
        sampleCustomer.setPan("ABCDE1234F");
        sampleCustomer.setEmail("updated@example.com");

        when(customerService.upDateCustomer(Mockito.eq(1L), any())).thenReturn(sampleCustomer);

        mockMvc.perform(put("/customers/{id}/update", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleCustomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("UpdatedName"))
                .andExpect(jsonPath("$.pan").value("ABCDE1234F"))
                .andExpect(jsonPath("$.email").value("updated@example.com"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(5)
    void testDeleteCustomer() throws Exception {
        Mockito.doNothing().when(customerService).delete(1L);

        mockMvc.perform(delete("/customers/{id}/delete", 1L))
                .andExpect(status().isNoContent());
    }

    // ---------------------------------------------------------------
    @Test
    @Order(6)
    void testRootEndpoint() throws Exception {
        mockMvc.perform(get("/customers/"))
                .andExpect(status().isOk())
                .andExpect(content().string("Customer-Service"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(7)
    void testGetCustomerById_NotFound() throws Exception {
        Mockito.when(customerService.getCustomerById(999L))
                .thenThrow(new RuntimeException("Customer not found"));

        mockMvc.perform(get("/customers/{id}", 999L))
                .andExpect(status().is5xxServerError());
    }
}

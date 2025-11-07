package com.bankapplicationmicroservices.bank_service.controller;

import com.bankapplicationmicroservices.bank_service.dto.BankAccountDto;
import com.bankapplicationmicroservices.bank_service.entity.AccountType;
import com.bankapplicationmicroservices.bank_service.service.BankAccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BankAccountControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private BankAccountService service;

    @InjectMocks
    private BankAccountController controller;

    private ObjectMapper objectMapper = new ObjectMapper();
    private BankAccountDto sample;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build(); // ✅ standalone setup (no Spring)
        sample = new BankAccountDto();
        sample.setAccountId(1L);
        sample.setCustomerId(100L);
        sample.setAccountType(AccountType.SAVINGS);
        sample.setBalance(5000.0);
        sample.setInterestRate(3.5);
    }

    // ---------------------------------------------------------------
    @Test
    @Order(1)
    void testCreateAccount_Success() throws Exception {
        Mockito.when(service.create(any())).thenReturn(sample);

        mockMvc.perform(post("/accounts/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("customerId", "100")
                        .content(objectMapper.writeValueAsString(sample)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(100))
                .andExpect(jsonPath("$.balance").value(5000.0));

        Mockito.verify(service, Mockito.times(1)).create(any());
    }

    // ---------------------------------------------------------------
    @Test
    @Order(2)
    void testCreateAccount_NotAllowed_WhenCustomerIdMismatch() throws Exception {
        // sending different customerId in param vs body should cause Bad Request (400)
        mockMvc.perform(post("/accounts/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("customerId", "101")
                        .content(objectMapper.writeValueAsString(sample)))
                .andExpect(status().isBadRequest()); // ✅ 400 is correct for validation mismatch
    }

    // ---------------------------------------------------------------
    @Test
    @Order(3)
    void testGetAllAccounts() throws Exception {
        Mockito.when(service.all()).thenReturn(List.of(sample));

        mockMvc.perform(get("/accounts/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(100))
                .andExpect(jsonPath("$[0].accountType").value("SAVINGS"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(4)
    void testGetAccountById() throws Exception {
        Mockito.when(service.get(1L)).thenReturn(sample);

        mockMvc.perform(get("/accounts/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(100))
                .andExpect(jsonPath("$.balance").value(5000.0));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(5)
    void testGetAccountsByCustomerId() throws Exception {
        Mockito.when(service.byCustomer(100L)).thenReturn(List.of(sample));

        mockMvc.perform(get("/accounts").param("customerId", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(100))
                .andExpect(jsonPath("$[0].balance").value(5000.0));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(6)
    void testUpdateAccount() throws Exception {
        sample.setInterestRate(4.0);
        Mockito.when(service.update(eq(1L), any())).thenReturn(sample);

        mockMvc.perform(put("/accounts/{id}/update", 1L)
                        .param("customerId", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sample)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interestRate").value(4.0));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(7)
    void testDeleteAccount() throws Exception {
        Mockito.doNothing().when(service).delete(1L);

        mockMvc.perform(delete("/accounts/{id}/delete", 1L)
                        .param("customerId", "100"))
                .andExpect(status().isNoContent());

        Mockito.verify(service, Mockito.times(1)).delete(1L);
    }

    // ---------------------------------------------------------------
    @Test
    @Order(8)
    void testDeposit() throws Exception {
        Mockito.when(service.deposit(eq(1L), eq(2000.0))).thenReturn(sample);

        mockMvc.perform(put("/accounts/{id}/deposit", 1L)
                        .param("amount", "2000")
                        .param("customerId", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(5000.0));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(9)
    void testWithdraw() throws Exception {
        Mockito.when(service.withdraw(eq(1L), eq(1000.0))).thenReturn(sample);

        mockMvc.perform(put("/accounts/{id}/withdraw", 1L)
                        .param("amount", "1000")
                        .param("customerId", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(100));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(10)
    void testGetBalance() throws Exception {
        Mockito.when(service.get(1L)).thenReturn(sample);

        mockMvc.perform(get("/accounts/{id}/balance", 1L)
                        .param("customerId", "100"))
                .andExpect(status().isOk())
                .andExpect(content().string("5000.0"));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(11)
    void testGetTopAccounts() throws Exception {
        Mockito.when(service.top()).thenReturn(List.of(sample));

        mockMvc.perform(get("/accounts/report/topaccounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance").value(5000.0));
    }

    // ---------------------------------------------------------------
    @Test
    @Order(12)
    void testGetByType() throws Exception {
        Mockito.when(service.byType(AccountType.SAVINGS)).thenReturn(List.of(sample));

        mockMvc.perform(get("/accounts/by-type")
                        .param("type", "SAVINGS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountType").value("SAVINGS"));
    }
}

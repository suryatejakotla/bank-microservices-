package com.bankapplicationmicroservices.transaction_service.controller;

import com.bankapplicationmicroservices.transaction_service.dto.TransactionDto;
import com.bankapplicationmicroservices.transaction_service.dto.TransferRequestDto;
import com.bankapplicationmicroservices.transaction_service.entity.Transaction;
import com.bankapplicationmicroservices.transaction_service.entity.Status;
import com.bankapplicationmicroservices.transaction_service.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
@ExtendWith(SpringExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @InjectMocks
    private TransactionService transactionService;

    private Transaction sampleTransaction;

    @BeforeEach
    void setup() {
        sampleTransaction = new Transaction();
        sampleTransaction.setTransactionId(UUID.randomUUID());
        sampleTransaction.setFromAccountId(1L);
        sampleTransaction.setToAccountId(2L);
        sampleTransaction.setAmount(100.0);
        sampleTransaction.setRemainingBalance(400.0);
        sampleTransaction.setStatus(Status.SUCCESS);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(1)
    void testCreateTransaction() throws Exception {
        TransactionDto dto = new TransactionDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(100.0);

        doNothing().when(transactionService).record(any(TransactionDto.class));

        mockMvc.perform(post("/trans/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());

        verify(transactionService, times(1)).record(any(TransactionDto.class));
    }

    // -----------------------------------------------------------------
    @Test
    @Order(2)
    void testTransferSuccess() throws Exception {
        TransferRequestDto req = new TransferRequestDto();
        req.setFromAccountId(1L);
        req.setToAccountId(2L);
        req.setAmount(200.0);

        doNothing().when(transactionService)
                .transfer(eq(1L), eq(2L), eq(200.0));

        mockMvc.perform(put("/trans/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(transactionService, times(1))
                .transfer(eq(1L), eq(2L), eq(200.0));
    }

    // -----------------------------------------------------------------
    @Test
    @Order(3)
    void testGetAllTransactions() throws Exception {
        when(transactionService.list()).thenReturn(List.of(sampleTransaction));

        mockMvc.perform(get("/trans/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fromAccountId").value(1L))
                .andExpect(jsonPath("$[0].amount").value(100.0));

        verify(transactionService, times(1)).list();
    }

    // -----------------------------------------------------------------
    @Test
    @Order(4)
    void testGetTransactionsByAccount() throws Exception {
        when(transactionService.forAccount(1L)).thenReturn(List.of(sampleTransaction));

        mockMvc.perform(get("/trans/all").param("accountId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].toAccountId").value(2L));

        verify(transactionService, times(1)).forAccount(1L);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(5)
    void testGetTransactionById() throws Exception {
        when(transactionService.byId(any(UUID.class))).thenReturn(Optional.of(sampleTransaction));

        mockMvc.perform(get("/trans/{id}", sampleTransaction.getTransactionId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromAccountId").value(1L))
                .andExpect(jsonPath("$.amount").value(100.0));

        verify(transactionService, times(1)).byId(any(UUID.class));
    }

    // -----------------------------------------------------------------
    @Test
    @Order(6)
    void testGetTransactionById_NotFound() throws Exception {
        when(transactionService.byId(any(UUID.class))).thenReturn(Optional.empty());

        mockMvc.perform(get("/trans/{id}", UUID.randomUUID()))
                .andExpect(status().is5xxServerError())
                .andExpect(result ->
                        result.getResolvedException().getMessage().contains("Transaction not found"));

        verify(transactionService, times(1)).byId(any(UUID.class));
    }

    // -----------------------------------------------------------------
    @Test
    @Order(7)
    void testGetByAccountEndpoint() throws Exception {
        when(transactionService.forAccount(2L)).thenReturn(List.of(sampleTransaction));

        mockMvc.perform(get("/trans/account/{accountId}", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fromAccountId").value(1L))
                .andExpect(jsonPath("$[0].toAccountId").value(2L))
                .andExpect(jsonPath("$[0].amount").value(100.0));

        verify(transactionService, times(1)).forAccount(2L);
    }
}

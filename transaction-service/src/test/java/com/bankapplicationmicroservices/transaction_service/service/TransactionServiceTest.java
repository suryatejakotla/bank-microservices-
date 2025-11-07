package com.bankapplicationmicroservices.transaction_service.service;

import com.bankapplicationmicroservices.transaction_service.client.BankAccountClient;
import com.bankapplicationmicroservices.transaction_service.dto.TransactionDto;
import com.bankapplicationmicroservices.transaction_service.entity.Status;
import com.bankapplicationmicroservices.transaction_service.entity.Transaction;
import com.bankapplicationmicroservices.transaction_service.entity.TransactionType;
import com.bankapplicationmicroservices.transaction_service.exception.BankAccountNotFoundException;
import com.bankapplicationmicroservices.transaction_service.exception.HighValueTransactionException;
import com.bankapplicationmicroservices.transaction_service.repository.TransactionRepo;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepo repo;

    @Mock
    private BankAccountClient accountClient;

    @InjectMocks
    private TransactionService transactionService;

    private Map<String, Object> accountFrom;
    private Map<String, Object> accountTo;
    private Transaction sampleTx;

    @BeforeEach
    void setup() {
        accountFrom = Map.of("balance", 5000.0);
        accountTo = Map.of("balance", 2000.0);

        sampleTx = new Transaction();
        sampleTx.setFromAccountId(1L);
        sampleTx.setToAccountId(2L);
        sampleTx.setAmount(500.0);
        sampleTx.setTransactionType(TransactionType.TRANSFER);
        sampleTx.setStatus(Status.SUCCESS);
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(1)
    void testRecordTransaction_Success() {
        TransactionDto dto = new TransactionDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(100.0);
        dto.setInitialBalance(5000.0);
        dto.setRemainingBalance(4900.0);
        dto.setTransactionType("DEPOSIT");
        dto.setStatus("SUCCESS");

        transactionService.record(dto);

        verify(repo, times(1)).save(any(Transaction.class));
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(2)
    void testTransfer_SuccessfulFlow() {
        when(accountClient.get(1L)).thenReturn(accountFrom);
        when(accountClient.get(2L)).thenReturn(accountTo);
        doNothing().when(accountClient).withdraw(1L, 1000.0);
        doNothing().when(accountClient).deposit(2L, 1000.0);
        when(accountClient.get(1L)).thenReturn(Map.of("balance", 4000.0));

        transactionService.transfer(1L, 2L, 1000.0);

        verify(accountClient).withdraw(1L, 1000.0);
        verify(accountClient).deposit(2L, 1000.0);
        verify(repo, times(1)).save(any(Transaction.class));
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(3)
    void testTransfer_HighValue_ThrowsException() {
        assertThatThrownBy(() ->
                transactionService.transfer(1L, 2L, 200_000.0))
                .isInstanceOf(HighValueTransactionException.class)
                .hasMessageContaining("Cannot be transferred more than");

        verifyNoInteractions(accountClient);
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(4)
    void testTransfer_AccountNotFound_ThrowsException() {
        when(accountClient.get(1L)).thenThrow(new RuntimeException("Not found"));

        assertThatThrownBy(() ->
                transactionService.transfer(1L, 2L, 100.0))
                .isInstanceOf(BankAccountNotFoundException.class)
                .hasMessageContaining("Source account");

        verify(repo, never()).save(any());
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(5)
    void testTransfer_FailedTransaction_Rollback() {
        when(accountClient.get(1L)).thenReturn(accountFrom);
        when(accountClient.get(2L)).thenReturn(accountTo);
        doThrow(new RuntimeException("Withdrawal failed")).when(accountClient).withdraw(1L, 100.0);
        doNothing().when(accountClient).deposit(1L, 100.0);

        assertThatThrownBy(() -> transactionService.transfer(1L, 2L, 100.0))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Withdrawal failed");

        verify(accountClient).deposit(1L, 100.0); // rollback
        verify(repo, times(1)).save(any(Transaction.class)); // FAILED status
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(6)
    void testTransfer_InvalidInput_Throws() {
        assertThatThrownBy(() -> transactionService.transfer(null, 2L, 100))
                .isInstanceOf(BankAccountNotFoundException.class);

        assertThatThrownBy(() -> transactionService.transfer(1L, 1L, 100))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be different");

        assertThatThrownBy(() -> transactionService.transfer(1L, 2L, -50))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(7)
    void testListAndById() {
        UUID id = UUID.randomUUID();
        when(repo.findAll()).thenReturn(List.of(sampleTx));
        when(repo.findById(id)).thenReturn(Optional.of(sampleTx));

        assertThat(transactionService.list()).hasSize(1);
        assertThat(transactionService.byId(id)).isPresent();

        verify(repo, times(1)).findAll();
        verify(repo, times(1)).findById(id);
    }

    // ----------------------------------------------------------------------
    @Test
    @Order(8)
    void testForAccount() {
        when(repo.findByFromAccountIdOrToAccountIdOrderByTimeStampDesc(1L, 1L))
                .thenReturn(List.of(sampleTx));

        List<Transaction> result = transactionService.forAccount(1L);

        assertThat(result).isNotEmpty();
        assertThat(result.get(0).getFromAccountId()).isEqualTo(1L);
    }
}

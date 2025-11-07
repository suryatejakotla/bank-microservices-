package com.bankapplicationmicroservices.bank_service.service;

import com.bankapplicationmicroservices.bank_service.client.CustomerClient;
import com.bankapplicationmicroservices.bank_service.client.TransactionClient;
import com.bankapplicationmicroservices.bank_service.dto.BankAccountDto;
import com.bankapplicationmicroservices.bank_service.dto.CustomerDto;
import com.bankapplicationmicroservices.bank_service.dto.TransactionDto;
import com.bankapplicationmicroservices.bank_service.entity.AccountType;
import com.bankapplicationmicroservices.bank_service.exception.*;
import com.bankapplicationmicroservices.bank_service.mapper.BankAccountMapper;
import com.bankapplicationmicroservices.bank_service.repository.BankAccountRepo;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BankAccountServiceIntegrationTest {

    @Mock
    private CustomerClient customerClient;

    @Mock
    private TransactionClient transactionClient;

    @Mock
    private BankAccountRepo bankAccountRepo;

    @Mock
    private BankAccountMapper mapper;

    @InjectMocks
    private BankAccountService bankAccountService;

    private BankAccountDto sample;

    @BeforeEach
    void setup() {
        sample = new BankAccountDto();
        sample.setCustomerId(10L);
        sample.setAccountType(AccountType.SAVINGS);
        sample.setBalance(5000.0);
        sample.setInterestRate(3.5);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(1)
    void testCreateBankAccount_Success() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object()); // simulate valid customer
        when(bankAccountRepo.save(any())).thenReturn(null);
        when(mapper.toDto(any())).thenReturn(sample);

        BankAccountDto saved = bankAccountService.create(sample);

        assertThat(saved).isNotNull();
        assertThat(saved.getBalance()).isEqualTo(5000.0);
        verify(customerClient, times(1)).getCustomer(10L);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(2)
    void testCreateBankAccount_InvalidCustomer_ThrowsException() {
        when(customerClient.getCustomer(99L)).thenThrow(new RuntimeException("Not found"));
        sample.setCustomerId(99L);

        assertThatThrownBy(() -> bankAccountService.create(sample))
                .isInstanceOf(NotACustomerException.class)
                .hasMessageContaining("99 is not a customer");
    }

    // -----------------------------------------------------------------
    @Test
    @Order(3)
    void testCreateBankAccount_MinimumBalanceViolation() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        sample.setBalance(500.0);

        assertThatThrownBy(() -> bankAccountService.create(sample))
                .isInstanceOf(MinimumBalanceExpection.class)
                .hasMessageContaining("Minimum Balance Should be 1000");
    }

    // -----------------------------------------------------------------
    @Test
    @Order(4)
    void testGetAndUpdateAccount() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        when(bankAccountRepo.save(any())).thenReturn(null);
        when(mapper.toDto(any())).thenReturn(sample);

        BankAccountDto saved = bankAccountService.create(sample);
        saved.setInterestRate(4.0);
        BankAccountDto updated = bankAccountService.update(1L, saved);

        assertThat(updated.getInterestRate()).isEqualTo(4.0);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(5)
    void testDeposit_Success() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        doNothing().when(transactionClient).record(any(TransactionDto.class));
        when(mapper.toDto(any())).thenReturn(sample);
        when(bankAccountRepo.findById(any())).thenReturn(Optional.ofNullable(null));

        BankAccountDto afterDeposit = bankAccountService.deposit(1L, 2000.0);

        assertThat(afterDeposit).isNotNull();
    }

    // -----------------------------------------------------------------
    @Test
    @Order(6)
    void testDeposit_HighValue_ThrowsException() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        when(mapper.toDto(any())).thenReturn(sample);

        assertThatThrownBy(() -> bankAccountService.deposit(1L, 200000))
                .isInstanceOf(HighValueTransactionException.class);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(7)
    void testWithdraw_Success() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        doNothing().when(transactionClient).record(any(TransactionDto.class));
        when(mapper.toDto(any())).thenReturn(sample);

        BankAccountDto afterWithdraw = bankAccountService.withdraw(1L, 2000.0);
        assertThat(afterWithdraw).isNotNull();
    }

    // -----------------------------------------------------------------
    @Test
    @Order(8)
    void testWithdraw_InsufficientFunds_ThrowsException() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        doNothing().when(transactionClient).record(any(TransactionDto.class));
        when(mapper.toDto(any())).thenReturn(sample);

        assertThatThrownBy(() -> bankAccountService.withdraw(1L, 10000.0))
                .isInstanceOf(InsufficientFundsException.class);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(9)
    void testFindByCustomer() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        when(bankAccountRepo.findByCustomerId(10L)).thenReturn(new ArrayList<>());
        when(mapper.toDto(any())).thenReturn(sample);

        List<BankAccountDto> accounts = bankAccountService.byCustomer(10L);
        assertThat(accounts).isNotNull();
        verify(customerClient, times(1)).getCustomer(10L);
    }

    // -----------------------------------------------------------------
    @Test
    @Order(10)
    void testDeleteAccount() {
        when(customerClient.getCustomer(10L)).thenReturn((CustomerDto) new Object());
        doNothing().when(transactionClient).record(any(TransactionDto.class));
        doNothing().when(bankAccountRepo).deleteById(any());

        bankAccountService.delete(1L);
        verify(bankAccountRepo, times(1)).deleteById(any());
    }

    // -----------------------------------------------------------------
    @Test
    @Order(11)
    void testGetAccount_NotFound_ThrowsException() {
        when(bankAccountRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bankAccountService.get(999L))
                .isInstanceOf(BankAccountNotFoundException.class);
    }

    // -----------------------------------------------------------------
}

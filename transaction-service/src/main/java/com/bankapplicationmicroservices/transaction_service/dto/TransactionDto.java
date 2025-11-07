package com.bankapplicationmicroservices.transaction_service.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class
TransactionDto {
    private Long fromAccountId;
    private Long toAccountId;
    private Double amount;
    private Double initialBalance;
    private Double remainingBalance;
    private String transactionType;
    private String status;
}

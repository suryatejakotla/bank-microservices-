package com.bankapplicationmicroservices.bank_service.dto;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {
    @NotNull(message = "From Account ID is required")
    @Positive(message = "From Account ID must be a positive number")
    private Long fromAccountId;

    @NotNull(message = "To Account ID is required")
    @Positive(message = "To Account ID must be a positive number")
    private Long toAccountId;

    @NotNull(message = "Transaction amount is required")
    @DecimalMin(value = "1.0", inclusive = true, message = "Minimum transaction amount must be ₹1")
    @Digits(integer = 12, fraction = 2, message = "Amount must be a valid number with up to 2 decimal places")
    private Double amount;

    @NotNull(message = "Initial balance is required")
    @DecimalMin(value = "0.0", message = "Initial balance cannot be negative")
    @Digits(integer = 12, fraction = 2, message = "Initial balance must have up to 2 decimal places")
    private Double initialBalance;

    @NotNull(message = "Remaining balance is required")
    @DecimalMin(value = "0.0", message = "Remaining balance cannot be negative")
    @Digits(integer = 12, fraction = 2, message = "Remaining balance must have up to 2 decimal places")
    private Double remainingBalance;

    @NotBlank(message = "Transaction type is required")
    @Pattern(regexp = "^(DEPOSIT|WITHDRAW|TRANSFER)$", message = "Transaction type must be DEPOSIT, WITHDRAW, or TRANSFER")
    private String transactionType;

    @NotBlank(message = "Transaction status is required")
    @Pattern(regexp = "^(SUCCESS|FAILED|PENDING)$", message = "Status must be SUCCESS, FAILED, or PENDING")
    private String status;
}

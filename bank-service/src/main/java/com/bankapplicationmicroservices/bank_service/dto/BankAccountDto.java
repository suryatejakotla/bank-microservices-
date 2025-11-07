package com.bankapplicationmicroservices.bank_service.dto;

import com.bankapplicationmicroservices.bank_service.entity.AccountType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class BankAccountDto {

    private Long accountId;

    @NotNull(message = "Customer ID is required")
    @Positive(message = "Customer ID must be a positive number")
    private Long customerId;

    @NotBlank(message = "Account holder username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "Username must contain only letters, numbers, and underscores")
    private String username;  // ✅ renamed from accountHolderName → username

    @NotNull(message = "Balance is required")
    @DecimalMin(value = "100.00", message = "Minimum balance must be ₹100")
    @Digits(integer = 12, fraction = 2, message = "Balance must be valid with up to 2 decimal places")
    private Double balance;

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.0", message = "Interest rate cannot be negative")
    @DecimalMax(value = "20.0", message = "Interest rate cannot exceed 20%")
    @Digits(integer = 2, fraction = 2)
    private Double interestRate;
}

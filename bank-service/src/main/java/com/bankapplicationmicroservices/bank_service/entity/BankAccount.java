package com.bankapplicationmicroservices.bank_service.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "bank_account",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"customerId", "username"})
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BankAccount {

    @Id
    @TableGenerator(
            name = "account_gen",
            table = "id_generator",
            pkColumnName = "gen_name",
            valueColumnName = "gen_value",
            pkColumnValue = "account_id",
            initialValue = 10000000,
            allocationSize = 1
    )
    @GeneratedValue(strategy = GenerationType.TABLE, generator = "account_gen")
    private Long accountId;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Long customerId;

    @NotBlank
    @Size(min = 3, max = 50)
    @Pattern(regexp = "^[A-Za-z0-9_]+$")
    @Column(nullable = false, length = 50)
    private String username;  // ✅ used instead of name

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false, length = 20)
    private AccountType accountType;

    @NotNull
    @DecimalMin(value = "100.0")
    @Column(nullable = false)
    private double balance;

    @DecimalMin(value = "0.0")
    @DecimalMax(value = "20.0")
    @Column(nullable = false)
    private Double interestRate = 0.0;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @PastOrPresent
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PastOrPresent
    private LocalDateTime lastTransaction;

    @PastOrPresent
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        if (this.accountType == AccountType.SAVINGS && this.interestRate == null)
            this.interestRate = 3.5;
        else if (this.accountType == AccountType.CURRENT && this.interestRate == null)
            this.interestRate = 0.0;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

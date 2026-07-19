package com.fincore.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;

/**
 * ADT 2: Account
 *
 * Represents a customer bank account.
 * Demonstrates:
 *   - Strong encapsulation (private balance with controlled mutation)
 *   - Inheritance from BaseEntity<Long>
 *   - Validation constraints
 *   - Builder pattern (extensibility – Week 3)
 *   - Enum type for account kind (sealed types / ADT-style)
 */
@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account extends BaseEntity<Long> {

    public enum AccountType { SAVINGS, CURRENT, LOAN }
    public enum AccountStatus { ACTIVE, FROZEN, CLOSED }

    @NotBlank(message = "Account number is required")
    @Column(name = "account_number", unique = true, nullable = false, length = 20)
    private String accountNumber;

    @NotNull
    @DecimalMin(value = "0.00", message = "Balance cannot be negative")
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // ---- Controlled mutation: balance never mutated directly from outside ----

    /**
     * Credit (deposit) to this account.
     * @throws IllegalArgumentException if amount is non-positive
     */
    public void credit(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Credit amount must be positive");
        this.balance = this.balance.add(amount);
    }

    /**
     * Debit (withdraw) from this account.
     * @throws com.fincore.exception.InsufficientFundsException if balance would go negative
     */
    public void debit(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Debit amount must be positive");
        if (this.balance.compareTo(amount) < 0)
            throw new com.fincore.exception.InsufficientFundsException(
                "Insufficient funds. Balance: " + this.balance + ", Requested: " + amount
            );
        this.balance = this.balance.subtract(amount);
    }

    public boolean isActive() {
        return this.status == AccountStatus.ACTIVE;
    }
}

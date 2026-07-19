package com.fincore.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * ADT 4: Transaction
 *
 * Represents a single financial transaction.
 * Demonstrates:
 *   - Immutable-style design (no setters on core fields once created)
 *   - Enum-based sealed type for transaction kind
 *   - ManyToOne relationship to Account
 */
@Entity
@Table(name = "transactions")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction extends BaseEntity<Long> {

    public enum TransactionType { DEPOSIT, WITHDRAWAL, TRANSFER, FEE }
    public enum TransactionStatus { PENDING, COMPLETED, FAILED, REVERSED }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @NotNull
    @DecimalMin("0.01")
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    @Column(length = 255)
    private String description;

    @Column(name = "reference_id", unique = true, length = 64)
    private String referenceId;

    // Controlled status mutation — only the service layer calls this
    public void markCompleted() { this.status = TransactionStatus.COMPLETED; }
    public void markFailed()    { this.status = TransactionStatus.FAILED;    }
    public void markReversed()  { this.status = TransactionStatus.REVERSED;  }
}

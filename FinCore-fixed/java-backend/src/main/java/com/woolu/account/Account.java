package com.woolu.account;

import com.woolu.common.ApiException;
import com.woolu.member.Institution;
import com.woolu.member.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A member's account at one institution.
 * SAVINGS, OSUSU and GOAL balances are money the member holds; a LOAN balance is the amount still owed.
 * The balance is only ever changed inside a locked transaction that also writes ledger lines.
 */
@Entity
@Table(name = "accounts")
@Getter
@NoArgsConstructor
public class Account {

    public enum Type { SAVINGS, OSUSU, LOAN, GOAL }

    public enum Status { ACTIVE, FROZEN, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "account_number", nullable = false, unique = true, length = 20)
    private String accountNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id")
    private Institution institution;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Setter
    @Column(nullable = false, length = 120)
    private String name;

    @Setter(AccessLevel.NONE)
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "GMD";

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ACTIVE;

    @Setter
    @Column(name = "loan_principal", precision = 19, scale = 2)
    private BigDecimal loanPrincipal;

    @Setter
    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Setter
    @Column(name = "next_due_amount", precision = 19, scale = 2)
    private BigDecimal nextDueAmount;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Account(String accountNumber, Member member, Institution institution, Type type, String name) {
        this.accountNumber = accountNumber;
        this.member = member;
        this.institution = institution;
        this.type = type;
        this.name = name;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public boolean holdsMoney() {
        return type == Type.SAVINGS || type == Type.OSUSU || type == Type.GOAL;
    }

    /** Money in: a deposit, contribution or incoming transfer. */
    public void credit(BigDecimal amount) {
        requirePositive(amount);
        if (!holdsMoney()) {
            throw new IllegalStateException("Cannot credit a loan account");
        }
        balance = balance.add(amount);
    }

    /** Money out. Never allows a negative balance. */
    public void debit(BigDecimal amount) {
        requirePositive(amount);
        if (!holdsMoney()) {
            throw new IllegalStateException("Cannot debit a loan account");
        }
        if (balance.compareTo(amount) < 0) {
            throw ApiException.unprocessable("INSUFFICIENT_FUNDS", "Not enough money in " + name);
        }
        balance = balance.subtract(amount);
    }

    /** Loan accounts: set the opening amount owed. */
    public void openLoan(BigDecimal principal) {
        requirePositive(principal);
        if (type != Type.LOAN) {
            throw new IllegalStateException("Not a loan account");
        }
        this.loanPrincipal = principal;
        this.balance = principal;
    }

    /** Loan accounts: a repayment reduces what is owed. */
    public void reduceOutstanding(BigDecimal amount) {
        requirePositive(amount);
        if (type != Type.LOAN) {
            throw new IllegalStateException("Not a loan account");
        }
        if (balance.compareTo(amount) < 0) {
            throw ApiException.unprocessable("OVERPAYMENT", "That is more than the amount still owed");
        }
        balance = balance.subtract(amount);
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw ApiException.badRequest("INVALID_AMOUNT", "Amount must be more than zero");
        }
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}

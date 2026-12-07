package com.woolu.loan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "loan_installments")
@Getter
@NoArgsConstructor
public class LoanInstallment {

    public enum Status { DUE, PARTIAL, PAID }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "loan_account_id", nullable = false)
    private UUID loanAccountId;

    @Column(nullable = false)
    private int seq;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "amount_due", nullable = false, precision = 19, scale = 2)
    private BigDecimal amountDue;

    @Column(name = "amount_paid", nullable = false, precision = 19, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.DUE;

    public LoanInstallment(UUID loanAccountId, int seq, LocalDate dueDate, BigDecimal amountDue) {
        this.loanAccountId = loanAccountId;
        this.seq = seq;
        this.dueDate = dueDate;
        this.amountDue = amountDue;
    }

    public BigDecimal remaining() {
        return amountDue.subtract(amountPaid);
    }

    /** Applies up to the remaining amount and returns what was used. */
    public BigDecimal apply(BigDecimal available) {
        BigDecimal used = available.min(remaining());
        if (used.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        amountPaid = amountPaid.add(used);
        status = remaining().signum() == 0 ? Status.PAID : Status.PARTIAL;
        return used;
    }
}

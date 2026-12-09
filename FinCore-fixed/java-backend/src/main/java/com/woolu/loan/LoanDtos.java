package com.woolu.loan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class LoanDtos {

    private LoanDtos() {
    }

    public record InstallmentView(int seq, LocalDate dueDate, BigDecimal amountDue, BigDecimal amountPaid, String status) {
        static InstallmentView of(LoanInstallment i) {
            return new InstallmentView(i.getSeq(), i.getDueDate(), i.getAmountDue(), i.getAmountPaid(), i.getStatus().name());
        }
    }

    public record LoanView(UUID accountId, String name, String institutionName, BigDecimal principal,
                           BigDecimal outstanding, BigDecimal repaid, LocalDate nextDueDate, BigDecimal nextDueAmount,
                           String status, List<InstallmentView> installments) {
    }

    public record RepayRequest(@NotNull UUID fromAccountId, @NotNull BigDecimal amount,
                               @NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    public record RepayReceipt(String reference, BigDecimal amount, BigDecimal outstanding, BigDecimal fromNewBalance,
                               Instant createdAt) {
    }
}

package com.woolu.transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class TransferDtos {

    private TransferDtos() {
    }

    /** Give either toPhone (a Woolu member) or toAccountNumber. */
    public record TransferRequest(@NotNull UUID fromAccountId,
                                  String toPhone,
                                  String toAccountNumber,
                                  @NotNull BigDecimal amount,
                                  @Size(max = 140) String note,
                                  @NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    public record TransferReceipt(String reference, BigDecimal amount, BigDecimal fee, UUID fromAccountId,
                                  String fromAccountName, BigDecimal newBalance, String recipientName,
                                  String recipientInstitution, Instant createdAt) {
    }
}

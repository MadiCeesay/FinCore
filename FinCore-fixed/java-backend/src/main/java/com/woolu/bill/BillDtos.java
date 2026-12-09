package com.woolu.bill;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BillDtos {

    private BillDtos() {
    }

    public record BillerView(String code, String name, String category, String referenceLabel) {
    }

    public record BillPaymentRequest(@NotNull UUID fromAccountId, @NotNull Biller biller,
                                     @NotBlank @Size(max = 40) String customerReference,
                                     @NotNull BigDecimal amount,
                                     @NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    /** token is set for prepaid electricity. sandbox=true means no real biller was paid. */
    public record BillReceipt(String reference, String billerName, String customerReference, BigDecimal amount,
                              String token, boolean sandbox, BigDecimal newBalance, Instant createdAt) {
    }
}

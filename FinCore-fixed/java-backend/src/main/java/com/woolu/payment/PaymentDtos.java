package com.woolu.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record DepositRequest(@NotNull UUID accountId, @NotNull PaymentIntent.Provider provider,
                                 @NotBlank String phone, @NotNull BigDecimal amount) {
    }

    public record DepositResponse(String reference, String status, BigDecimal amount, String provider,
                                  String checkoutUrl, String message) {
    }

    /** Body our webhook accepts. A real provider's format is mapped onto this in its adapter. */
    public record WebhookEvent(String reference, String providerReference, String status) {
    }
}

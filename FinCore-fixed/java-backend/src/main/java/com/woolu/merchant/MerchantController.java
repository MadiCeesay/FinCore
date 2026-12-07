package com.woolu.merchant;

import com.woolu.account.Account;
import com.woolu.account.AccountRepository;
import com.woolu.auth.CurrentMember;
import com.woolu.common.ApiException;
import com.woolu.transfer.TransferDtos;
import com.woolu.transfer.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

/** Scan to pay. A QR code holds "woolu:merchant:CODE"; the app reads it and calls these endpoints. */
@Tag(name = "Scan to pay")
@RestController
@RequestMapping("/api/v1/merchants")
public class MerchantController {

    private final MerchantRepository merchants;
    private final AccountRepository accounts;
    private final TransferService transfers;

    public MerchantController(MerchantRepository merchants, AccountRepository accounts, TransferService transfers) {
        this.merchants = merchants;
        this.accounts = accounts;
        this.transfers = transfers;
    }

    public record MerchantView(String code, String name, String institutionName) {
    }

    public record PayRequest(@NotNull UUID fromAccountId, @NotNull BigDecimal amount,
                             @NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    @Operation(summary = "Look up a shop by its code before paying")
    @GetMapping("/{code}")
    @Transactional(readOnly = true)
    public MerchantView lookup(@PathVariable String code) {
        Merchant merchant = active(code);
        Account account = accounts.findById(merchant.getAccountId()).orElseThrow(() -> ApiException.notFound("Shop"));
        return new MerchantView(merchant.getCode(), merchant.getName(), account.getInstitution().getName());
    }

    @Operation(summary = "Pay a shop. Needs an Idempotency-Key like any payment.")
    @PostMapping("/{code}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public TransferDtos.TransferReceipt pay(@AuthenticationPrincipal Jwt jwt,
                                            @RequestHeader("Idempotency-Key") String idempotencyKey,
                                            @PathVariable String code,
                                            @Valid @RequestBody PayRequest request) {
        Merchant merchant = active(code);
        String accountNumber = accounts.findById(merchant.getAccountId())
                .map(Account::getAccountNumber)
                .orElseThrow(() -> ApiException.notFound("Shop"));
        return transfers.payMerchant(CurrentMember.id(jwt), idempotencyKey, request.fromAccountId(), accountNumber,
                merchant.getName(), request.amount(), request.pin());
    }

    private Merchant active(String code) {
        return merchants.findByCode(code.trim())
                .filter(m -> m.getStatus() == Merchant.Status.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "No shop uses this number"));
    }
}

package com.woolu.transfer;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Transfers")
@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transfers;

    public TransferController(TransferService transfers) {
        this.transfers = transfers;
    }

    @Operation(summary = "Send money. Send a new Idempotency-Key (e.g. a UUID) per transfer; reuse it only to retry.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferDtos.TransferReceipt transfer(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestHeader("Idempotency-Key") String idempotencyKey,
                                                 @Valid @RequestBody TransferDtos.TransferRequest request) {
        return transfers.transfer(CurrentMember.id(jwt), idempotencyKey, request);
    }
}

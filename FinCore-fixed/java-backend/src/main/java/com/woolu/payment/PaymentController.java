package com.woolu.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.woolu.auth.CurrentMember;
import com.woolu.common.ApiException;
import com.woolu.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

@Tag(name = "Mobile money")
@RestController
public class PaymentController {

    private final PaymentService payments;
    private final PaymentCompletionService completion;
    private final AppProperties props;
    private final ObjectMapper mapper;

    public PaymentController(PaymentService payments, PaymentCompletionService completion, AppProperties props,
                             ObjectMapper mapper) {
        this.payments = payments;
        this.completion = completion;
        this.props = props;
        this.mapper = mapper;
    }

    @Operation(summary = "Add money from Wave, QMoney or Afrimoney into a savings or osusu account")
    @PostMapping("/api/v1/deposits/mobile-money")
    public PaymentDtos.DepositResponse deposit(@AuthenticationPrincipal Jwt jwt,
                                               @RequestHeader("Idempotency-Key") String idempotencyKey,
                                               @Valid @RequestBody PaymentDtos.DepositRequest request) {
        return payments.startDeposit(CurrentMember.id(jwt), idempotencyKey, request);
    }

    @Operation(summary = "Check a deposit's status (the app polls this after the payer approves)")
    @GetMapping("/api/v1/deposits/{reference}")
    public PaymentDtos.DepositResponse status(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return payments.status(CurrentMember.id(jwt), reference);
    }

    @Operation(summary = "Provider callback. Signed with HMAC-SHA256 of the raw body in X-Woolu-Signature (hex).")
    @PostMapping("/api/v1/webhooks/payments/{provider}")
    public Map<String, Object> webhook(@PathVariable String provider,
                                       @RequestHeader(value = "X-Woolu-Signature", required = false) String signature,
                                       @RequestBody String rawBody) throws Exception {
        String secret = props.getPayments().getWebhookSecret();
        if (secret == null || secret.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WEBHOOK_NOT_CONFIGURED", "Webhooks are not configured");
        }
        if (signature == null || !validSignature(secret, rawBody, signature)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_SIGNATURE", "Invalid signature");
        }
        PaymentDtos.WebhookEvent event = mapper.readValue(rawBody, PaymentDtos.WebhookEvent.class);
        if (event.reference() == null || event.status() == null) {
            throw ApiException.badRequest("BAD_EVENT", "reference and status are required");
        }
        PaymentIntent intent = "SUCCESS".equalsIgnoreCase(event.status())
                ? completion.complete(event.reference(), event.providerReference())
                : completion.fail(event.reference(), event.providerReference());
        return Map.of("received", true, "status", intent.getStatus().name());
    }

    private static boolean validSignature(String secret, String body, String signature) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}

package com.woolu.bill;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Bills")
@RestController
@RequestMapping("/api/v1/bills")
public class BillController {

    private final BillService bills;

    public BillController(BillService bills) {
        this.bills = bills;
    }

    @GetMapping("/billers")
    public List<BillDtos.BillerView> billers() {
        return bills.catalog();
    }

    @Operation(summary = "Pay a bill or buy airtime (sandbox until a biller aggregator is connected)")
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public BillDtos.BillReceipt pay(@AuthenticationPrincipal Jwt jwt,
                                    @RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody BillDtos.BillPaymentRequest request) {
        return bills.pay(CurrentMember.id(jwt), idempotencyKey, request);
    }
}

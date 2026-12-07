package com.woolu.loan;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Loans")
@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanService loans;

    public LoanController(LoanService loans) {
        this.loans = loans;
    }

    @Operation(summary = "Loan summary and repayment schedule")
    @GetMapping("/{loanAccountId}")
    public LoanDtos.LoanView detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID loanAccountId) {
        return loans.detail(CurrentMember.id(jwt), loanAccountId);
    }

    @Operation(summary = "Repay from a savings account")
    @PostMapping("/{loanAccountId}/repayments")
    public LoanDtos.RepayReceipt repay(@AuthenticationPrincipal Jwt jwt,
                                       @RequestHeader("Idempotency-Key") String idempotencyKey,
                                       @PathVariable UUID loanAccountId,
                                       @Valid @RequestBody LoanDtos.RepayRequest request) {
        return loans.repay(CurrentMember.id(jwt), idempotencyKey, loanAccountId, request);
    }
}

package com.fincore.controller;

import com.fincore.model.Account;
import com.fincore.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * AccountController – REST API for account operations.
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Account>> getAccountsByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(accountService.getAccountsByCustomer(customerId));
    }

    @GetMapping("/customer/{customerId}/active")
    public ResponseEntity<List<Account>> getActiveAccounts(@PathVariable Long customerId) {
        return ResponseEntity.ok(accountService.getActiveAccounts(customerId));
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<Account> getAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.getByAccountNumber(accountNumber));
    }

    @PostMapping("/open")
    public ResponseEntity<Account> openAccount(
            @RequestParam Long customerId,
            @RequestParam Account.AccountType type) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.openAccount(customerId, type));
    }

    @PostMapping("/{accountNumber}/deposit")
    public ResponseEntity<Account> deposit(
            @PathVariable String accountNumber,
            @RequestBody Map<String, BigDecimal> body) {
        return ResponseEntity.ok(accountService.deposit(accountNumber, body.get("amount")));
    }

    @PostMapping("/{accountNumber}/withdraw")
    public ResponseEntity<Account> withdraw(
            @PathVariable String accountNumber,
            @RequestBody Map<String, BigDecimal> body) {
        return ResponseEntity.ok(accountService.withdraw(accountNumber, body.get("amount")));
    }
}

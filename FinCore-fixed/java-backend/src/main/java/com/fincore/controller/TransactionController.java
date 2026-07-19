package com.fincore.controller;

import com.fincore.model.Transaction;
import com.fincore.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * TransactionController – REST API for transfers and history.
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    public ResponseEntity<Map<String, String>> transfer(@RequestBody Map<String, String> body) {
        transactionService.transfer(
                body.get("from"),
                body.get("to"),
                new BigDecimal(body.get("amount"))
        );
        return ResponseEntity.ok(Map.of("status", "Transfer completed successfully"));
    }

    @GetMapping("/history/{accountId}")
    public ResponseEntity<List<Transaction>> getHistory(@PathVariable Long accountId) {
        return ResponseEntity.ok(transactionService.getHistory(accountId));
    }
}

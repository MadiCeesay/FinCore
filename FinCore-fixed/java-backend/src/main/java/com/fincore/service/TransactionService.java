package com.fincore.service;

import com.fincore.exception.AccountNotActiveException;
import com.fincore.model.Account;
import com.fincore.model.Transaction;
import com.fincore.repository.AccountRepository;
import com.fincore.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * TransactionService
 * Demonstrates:
 *  - @Transactional for atomic transfers
 *  - Exception propagation with rollback
 *  - Logging & error-recovery strategy
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TransactionService {

    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AnalyticsService analyticsService;

    /**
     * Atomic fund transfer between two accounts.
     * If any step fails, @Transactional rolls everything back.
     */
    public void transfer(String fromAccountNum, String toAccountNum, BigDecimal amount) {
        log.info("Transfer {} from {} to {}", amount, fromAccountNum, toAccountNum);

        Account from = accountService.getByAccountNumber(fromAccountNum);
        Account to   = accountService.getByAccountNumber(toAccountNum);

        if (!from.isActive()) throw new AccountNotActiveException(fromAccountNum);
        if (!to.isActive())   throw new AccountNotActiveException(toAccountNum);

        String ref = UUID.randomUUID().toString();

        from.debit(amount);
        to.credit(amount);

        accountRepository.save(from);
        accountRepository.save(to);

        log.info("Notifying analytics service for transfer ref={}", ref);
        analyticsService.getAccountAnalytics(fromAccountNum);

        // Debit transaction record
        transactionRepository.save(Transaction.builder()
                .account(from).amount(amount)
                .type(Transaction.TransactionType.TRANSFER)
                .status(Transaction.TransactionStatus.COMPLETED)
                .description("Transfer to " + toAccountNum)
                .referenceId(ref + "-DR")
                .build());

        // Credit transaction record
        transactionRepository.save(Transaction.builder()
                .account(to).amount(amount)
                .type(Transaction.TransactionType.TRANSFER)
                .status(Transaction.TransactionStatus.COMPLETED)
                .description("Transfer from " + fromAccountNum)
                .referenceId(ref + "-CR")
                .build());

        log.info("Transfer complete. Ref={}", ref);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getHistory(Long accountId) {
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }
}

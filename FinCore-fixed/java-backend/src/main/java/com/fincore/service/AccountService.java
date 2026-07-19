package com.fincore.service;

import com.fincore.exception.AccountNotActiveException;
import com.fincore.exception.ResourceNotFoundException;
import com.fincore.model.Account;
import com.fincore.model.Customer;
import com.fincore.model.Transaction;
import com.fincore.repository.AccountRepository;
import com.fincore.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * AccountService
 * Demonstrates:
 *  - Generics via repository
 *  - Lambda expressions (Predicate, Consumer, streams)
 *  - Functional interfaces
 *  - Higher-order usage in filterAccounts()
 *  - Exception propagation through the hierarchy
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerService customerService;

    // ---- Functional interface: reusable account predicate ----
    private static final Predicate<Account> IS_ACTIVE =
            account -> account.getStatus() == Account.AccountStatus.ACTIVE;

    @Transactional(readOnly = true)
    @Cacheable(value = "accounts", key = "#customerId")
    public List<Account> getAccountsByCustomer(Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public Account getByAccountNumber(String number) {
        return accountRepository.findByAccountNumber(number)
                .orElseThrow(() -> new ResourceNotFoundException("Account", number));
    }

    /**
     * Higher-order method: filter a customer's accounts using any Predicate<Account>.
     * Demonstrates lambda / functional interface usage.
     */
    public List<Account> filterAccounts(Long customerId, Predicate<Account> predicate) {
        return getAccountsByCustomer(customerId)
                .stream()
                .filter(predicate)           // lambda passed as argument
                .collect(Collectors.toList());
    }

    public List<Account> getActiveAccounts(Long customerId) {
        return filterAccounts(customerId, IS_ACTIVE);   // reuse predicate
    }

    @CacheEvict(value = "accounts", key = "#customerId")
    public Account openAccount(Long customerId, Account.AccountType type) {
        Customer customer = customerService.getCustomerById(customerId);
        String accNum = generateAccountNumber();
        Account account = Account.builder()
                .accountNumber(accNum)
                .accountType(type)
                .balance(BigDecimal.ZERO)
                .status(Account.AccountStatus.ACTIVE)
                .customer(customer)
                .build();
        Account saved = accountRepository.save(account);
        log.info("Opened account {} for customer {}", accNum, customerId);
        return saved;
    }

    public Account deposit(String accountNumber, BigDecimal amount) {
        return applyTransaction(accountNumber, amount,
                Transaction.TransactionType.DEPOSIT,
                acc -> acc.credit(amount),
                "Deposit of " + amount);
    }

    public Account withdraw(String accountNumber, BigDecimal amount) {
        return applyTransaction(accountNumber, amount,
                Transaction.TransactionType.WITHDRAWAL,
                acc -> acc.debit(amount),
                "Withdrawal of " + amount);
    }

    /**
     * Generic transaction applier — Consumer<Account> lambda defines operation.
     * Demonstrates functional interface (Consumer) + lambda expressions.
     */
    private Account applyTransaction(String accountNumber, BigDecimal amount,
                                     Transaction.TransactionType type,
                                     Consumer<Account> operation,
                                     String description) {
        Account account = getByAccountNumber(accountNumber);
        if (!account.isActive())
            throw new AccountNotActiveException(accountNumber);

        operation.accept(account);   // apply the lambda
        accountRepository.save(account);

        // Record the transaction
        Transaction tx = Transaction.builder()
                .account(account)
                .amount(amount)
                .type(type)
                .status(Transaction.TransactionStatus.COMPLETED)
                .description(description)
                .referenceId(UUID.randomUUID().toString())
                .build();
        transactionRepository.save(tx);

        log.info("Transaction {} completed on account {}", type, accountNumber);
        return account;
    }

    private String generateAccountNumber() {
        return "FIN" + System.currentTimeMillis();
    }
}

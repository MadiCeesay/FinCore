package com.fincore;

import com.fincore.exception.InsufficientFundsException;
import com.fincore.exception.ResourceNotFoundException;
import com.fincore.model.Account;
import com.fincore.model.Customer;
import com.fincore.repository.AccountRepository;
import com.fincore.repository.TransactionRepository;
import com.fincore.service.AccountService;
import com.fincore.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountService.
 * Week 3: Testing & Evaluation requirement.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private CustomerService customerService;

    @InjectMocks private AccountService accountService;

    private Account testAccount;
    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        testCustomer = Customer.builder()
                .firstName("Babou").lastName("Ceesay")
                .email("babou@fincore.gm").country("Gambia")
                .build();

        testAccount = Account.builder()
                .accountNumber("FIN123456")
                .balance(new BigDecimal("1000.00"))
                .accountType(Account.AccountType.SAVINGS)
                .status(Account.AccountStatus.ACTIVE)
                .customer(testCustomer)
                .build();
    }

    @Test
    @DisplayName("Deposit: balance increases correctly")
    void deposit_increasesBalance() {
        when(accountRepository.findByAccountNumber("FIN123456"))
                .thenReturn(Optional.of(testAccount));
        when(accountRepository.save(any())).thenReturn(testAccount);
        when(transactionRepository.save(any())).thenReturn(null);

        Account result = accountService.deposit("FIN123456", new BigDecimal("500.00"));

        assertThat(result.getBalance()).isEqualByComparingTo("1500.00");
    }

    @Test
    @DisplayName("Withdraw: balance decreases correctly")
    void withdraw_decreasesBalance() {
        when(accountRepository.findByAccountNumber("FIN123456"))
                .thenReturn(Optional.of(testAccount));
        when(accountRepository.save(any())).thenReturn(testAccount);
        when(transactionRepository.save(any())).thenReturn(null);

        Account result = accountService.withdraw("FIN123456", new BigDecimal("200.00"));

        assertThat(result.getBalance()).isEqualByComparingTo("800.00");
    }

    @Test
    @DisplayName("Withdraw: throws InsufficientFundsException when balance too low")
    void withdraw_throwsInsufficientFunds() {
        when(accountRepository.findByAccountNumber("FIN123456"))
                .thenReturn(Optional.of(testAccount));

        assertThatThrownBy(() ->
                accountService.withdraw("FIN123456", new BigDecimal("9999.00"))
        ).isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    @DisplayName("getByAccountNumber: throws ResourceNotFoundException for unknown account")
    void getByAccountNumber_notFound() {
        when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                accountService.getByAccountNumber("UNKNOWN")
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("filterAccounts: predicate filters correctly")
    void filterAccounts_withPredicate() {
        // This test validates the higher-order lambda predicate mechanism
        testAccount.setStatus(Account.AccountStatus.FROZEN);
        var accounts = java.util.List.of(testAccount);
        when(accountRepository.findByCustomerId(1L)).thenReturn(accounts);

        var activeAccounts = accountService.getActiveAccounts(1L);

        assertThat(activeAccounts).isEmpty();
    }
}

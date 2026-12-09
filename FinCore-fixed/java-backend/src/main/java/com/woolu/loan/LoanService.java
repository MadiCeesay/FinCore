package com.woolu.loan;

import com.woolu.account.Account;
import com.woolu.account.AccountLocker;
import com.woolu.account.AccountService;
import com.woolu.auth.PinVerifier;
import com.woolu.common.ApiException;
import com.woolu.common.IdempotencyService;
import com.woolu.common.Money;
import com.woolu.common.Notifier;
import com.woolu.common.References;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.LedgerService;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LoanService {

    private final AccountService accounts;
    private final AccountLocker locker;
    private final LoanInstallmentRepository installments;
    private final LedgerService ledger;
    private final TransactionRepository transactions;
    private final IdempotencyService idempotency;
    private final PinVerifier pins;
    private final Notifier notifier;
    private final TransactionTemplate tx;

    public LoanService(AccountService accounts, AccountLocker locker, LoanInstallmentRepository installments,
                       LedgerService ledger, TransactionRepository transactions, IdempotencyService idempotency,
                       PinVerifier pins, Notifier notifier, TransactionTemplate tx) {
        this.accounts = accounts;
        this.locker = locker;
        this.installments = installments;
        this.ledger = ledger;
        this.transactions = transactions;
        this.idempotency = idempotency;
        this.pins = pins;
        this.notifier = notifier;
        this.tx = tx;
    }

    @Transactional(readOnly = true)
    public LoanDtos.LoanView detail(UUID memberId, UUID loanAccountId) {
        Account loan = accounts.requireOwned(memberId, loanAccountId);
        if (loan.getType() != Account.Type.LOAN) {
            throw ApiException.notFound("Loan");
        }
        List<LoanInstallment> schedule = installments.findByLoanAccountIdOrderBySeq(loan.getId());
        LoanInstallment next = schedule.stream()
                .filter(i -> i.getStatus() != LoanInstallment.Status.PAID).findFirst().orElse(null);
        BigDecimal principal = loan.getLoanPrincipal() == null ? loan.getBalance() : loan.getLoanPrincipal();
        return new LoanDtos.LoanView(loan.getId(), loan.getName(), loan.getInstitution().getName(), principal,
                loan.getBalance(), principal.subtract(loan.getBalance()),
                next == null ? null : next.getDueDate(), next == null ? null : next.remaining(),
                loan.getStatus().name(), schedule.stream().map(LoanDtos.InstallmentView::of).toList());
    }

    public LoanDtos.RepayReceipt repay(UUID memberId, String idempotencyKey, UUID loanAccountId, LoanDtos.RepayRequest req) {
        pins.verify(memberId, req.pin());
        BigDecimal amount = Money.normalize(req.amount());
        String fingerprint = "repay|" + loanAccountId + "|" + req.fromAccountId() + "|" + amount.toPlainString();
        return tx.execute(status -> idempotency.run(memberId, idempotencyKey, fingerprint, LoanDtos.RepayReceipt.class, () -> {
            Map<UUID, Account> locked = locker.lockAll(loanAccountId, req.fromAccountId());
            Account loan = locked.get(loanAccountId);
            Account from = locked.get(req.fromAccountId());
            if (!loan.getMember().getId().equals(memberId) || !from.getMember().getId().equals(memberId)
                    || loan.getType() != Account.Type.LOAN) {
                throw ApiException.notFound("Account");
            }
            if (from.getType() != Account.Type.SAVINGS || !from.isActive()) {
                throw ApiException.unprocessable("ACCOUNT_CANNOT_SEND", "Repay from an active savings account");
            }
            if (!loan.isActive()) {
                throw ApiException.unprocessable("LOAN_NOT_ACTIVE", "This loan is not active");
            }

            from.debit(amount);
            loan.reduceOutstanding(amount);

            BigDecimal left = amount;
            for (LoanInstallment installment : installments.findByLoanAccountIdOrderBySeq(loan.getId())) {
                if (left.signum() <= 0) {
                    break;
                }
                left = left.subtract(installment.apply(left));
            }
            if (loan.getBalance().signum() == 0) {
                loan.setStatus(Account.Status.CLOSED);
            }

            String reference = References.newReference("LR");
            ledger.entry(reference, "LOAN_REPAYMENT", "Repayment of loan " + loan.getAccountNumber())
                    .debit(from.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                    .credit(loan.getId(), GlCodes.LOANS_RECEIVABLE, amount)
                    .post();

            Instant now = Instant.now();
            transactions.save(TransactionRecord.builder()
                    .memberId(memberId).accountId(from.getId())
                    .direction(TransactionRecord.Direction.OUT).type(TransactionRecord.Type.LOAN_REPAYMENT)
                    .amount(amount).balanceAfter(from.getBalance())
                    .counterparty(loan.getInstitution().getName())
                    .description("Repayment · " + loan.getName())
                    .reference(reference).createdAt(now).build());

            notifier.smsAfterCommit(loan.getMember().getPhone(), "Woolu: loan repayment of " + Money.format(amount)
                    + " received. Left to repay " + Money.format(loan.getBalance()) + ". Ref " + reference + ".");
            return new LoanDtos.RepayReceipt(reference, amount, loan.getBalance(), from.getBalance(), now);
        }));
    }
}

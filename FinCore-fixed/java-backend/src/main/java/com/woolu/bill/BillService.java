package com.woolu.bill;

import com.woolu.account.Account;
import com.woolu.account.AccountLocker;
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
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class BillService {

    private final AccountLocker locker;
    private final LedgerService ledger;
    private final TransactionRepository transactions;
    private final IdempotencyService idempotency;
    private final PinVerifier pins;
    private final Notifier notifier;
    private final TransactionTemplate tx;

    public BillService(AccountLocker locker, LedgerService ledger, TransactionRepository transactions,
                       IdempotencyService idempotency, PinVerifier pins, Notifier notifier,
                       TransactionTemplate tx) {
        this.locker = locker;
        this.ledger = ledger;
        this.transactions = transactions;
        this.idempotency = idempotency;
        this.pins = pins;
        this.notifier = notifier;
        this.tx = tx;
    }

    public List<BillDtos.BillerView> catalog() {
        return Arrays.stream(Biller.values())
                .map(b -> new BillDtos.BillerView(b.name(), b.displayName(), b.category(), b.referenceLabel()))
                .toList();
    }

    public BillDtos.BillReceipt pay(UUID memberId, String idempotencyKey, BillDtos.BillPaymentRequest req) {
        pins.verify(memberId, req.pin());
        BigDecimal amount = Money.normalize(req.amount());
        String customerRef = req.customerReference().trim();
        String fingerprint = "bill|" + req.fromAccountId() + "|" + req.biller() + "|" + customerRef + "|" + amount.toPlainString();
        return tx.execute(status -> idempotency.run(memberId, idempotencyKey, fingerprint, BillDtos.BillReceipt.class, () -> {
            Account from = locker.lock(req.fromAccountId());
            if (!from.getMember().getId().equals(memberId)) {
                throw ApiException.notFound("Account");
            }
            if (from.getType() != Account.Type.SAVINGS || !from.isActive()) {
                throw ApiException.unprocessable("ACCOUNT_CANNOT_SEND", "Bills can only be paid from an active savings account");
            }
            from.debit(amount);

            Biller biller = req.biller();
            String reference = References.newReference("BL");
            ledger.entry(reference, "BILL_PAYMENT", biller.displayName() + " " + customerRef)
                    .debit(from.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                    .credit(null, GlCodes.BILLS_PAYABLE + biller.name(), amount)
                    .post();

            Instant now = Instant.now();
            transactions.save(TransactionRecord.builder()
                    .memberId(memberId).accountId(from.getId())
                    .direction(TransactionRecord.Direction.OUT).type(TransactionRecord.Type.BILL_PAYMENT)
                    .amount(amount).balanceAfter(from.getBalance())
                    .counterparty(biller.displayName())
                    .description(biller.displayName() + " · " + customerRef)
                    .reference(reference).createdAt(now).build());

            String token = biller.issuesToken() ? groupedToken() : null;
            notifier.smsAfterCommit(from.getMember().getPhone(), "Woolu: paid " + Money.format(amount) + " to "
                    + biller.displayName() + (token != null ? ". Token " + token : "") + ". Ref " + reference + ".");
            return new BillDtos.BillReceipt(reference, biller.displayName(), customerRef, amount, token, true,
                    from.getBalance(), now);
        }));
    }

    private static String groupedToken() {
        String digits = References.digits(20);
        return String.join("-", digits.substring(0, 4), digits.substring(4, 8), digits.substring(8, 12),
                digits.substring(12, 16), digits.substring(16, 20));
    }
}

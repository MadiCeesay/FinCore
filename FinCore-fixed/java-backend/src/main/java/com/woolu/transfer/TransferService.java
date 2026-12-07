package com.woolu.transfer;

import com.woolu.account.Account;
import com.woolu.account.AccountLocker;
import com.woolu.account.AccountNumbers;
import com.woolu.account.AccountRepository;
import com.woolu.auth.PinVerifier;
import com.woolu.common.ApiException;
import com.woolu.common.IdempotencyService;
import com.woolu.common.Money;
import com.woolu.common.Notifier;
import com.woolu.common.Phones;
import com.woolu.common.References;
import com.woolu.config.AppProperties;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.LedgerService;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accounts;
    private final AccountLocker locker;
    private final MemberRepository members;
    private final TransactionRepository transactions;
    private final LedgerService ledger;
    private final IdempotencyService idempotency;
    private final PinVerifier pins;
    private final Notifier notifier;
    private final AppProperties props;
    private final TransactionTemplate tx;

    public TransferService(AccountRepository accounts, AccountLocker locker, MemberRepository members,
                           TransactionRepository transactions, LedgerService ledger, IdempotencyService idempotency,
                           PinVerifier pins, Notifier notifier, AppProperties props, TransactionTemplate tx) {
        this.accounts = accounts;
        this.locker = locker;
        this.members = members;
        this.transactions = transactions;
        this.ledger = ledger;
        this.idempotency = idempotency;
        this.pins = pins;
        this.notifier = notifier;
        this.props = props;
        this.tx = tx;
    }

    /** The PIN is checked first, outside the money transaction, so a wrong PIN never holds account locks. */
    public TransferDtos.TransferReceipt transfer(UUID memberId, String idempotencyKey, TransferDtos.TransferRequest req) {
        pins.verify(memberId, req.pin());
        BigDecimal amount = Money.normalize(req.amount());
        String fingerprint = "transfer|" + req.fromAccountId() + "|" + req.toPhone() + "|" + req.toAccountNumber()
                + "|" + amount.toPlainString() + "|" + req.note();
        return tx.execute(status -> idempotency.run(memberId, idempotencyKey, fingerprint,
                TransferDtos.TransferReceipt.class,
                () -> execute(memberId, req, amount, TransactionRecord.Type.TRANSFER_OUT, null)));
    }

    /** Pays a shop (scan to pay). Same safety as a transfer; shows the shop's name instead of the owner's. */
    public TransferDtos.TransferReceipt payMerchant(UUID memberId, String idempotencyKey, UUID fromAccountId,
                                                    String merchantAccountNumber, String merchantName,
                                                    BigDecimal rawAmount, String pin) {
        pins.verify(memberId, pin);
        BigDecimal amount = Money.normalize(rawAmount);
        TransferDtos.TransferRequest req = new TransferDtos.TransferRequest(fromAccountId, null,
                merchantAccountNumber, amount, "Paid " + merchantName, pin);
        String fingerprint = "merchant|" + fromAccountId + "|" + merchantAccountNumber + "|" + amount.toPlainString();
        return tx.execute(status -> idempotency.run(memberId, idempotencyKey, fingerprint,
                TransferDtos.TransferReceipt.class,
                () -> execute(memberId, req, amount, TransactionRecord.Type.MERCHANT_PAYMENT, merchantName)));
    }

    private TransferDtos.TransferReceipt execute(UUID memberId, TransferDtos.TransferRequest req, BigDecimal amount,
                                                 TransactionRecord.Type outType, String displayName) {
        UUID destinationId = resolveDestination(req);
        if (destinationId.equals(req.fromAccountId())) {
            throw ApiException.badRequest("SAME_ACCOUNT", "You can't send money to the same account");
        }

        Map<UUID, Account> locked = locker.lockAll(req.fromAccountId(), destinationId);
        Account from = locked.get(req.fromAccountId());
        Account to = locked.get(destinationId);

        Member sender = from.getMember();
        if (!sender.getId().equals(memberId)) {
            throw ApiException.notFound("Account");
        }
        if (from.getType() != Account.Type.SAVINGS || !from.isActive()) {
            throw ApiException.unprocessable("ACCOUNT_CANNOT_SEND", "Money can only be sent from an active savings account");
        }
        if (!to.holdsMoney() || !to.isActive()) {
            throw ApiException.unprocessable("ACCOUNT_CANNOT_RECEIVE", "That account can't receive money");
        }
        boolean crossInstitution = !from.getInstitution().getId().equals(to.getInstitution().getId());
        if (crossInstitution && !props.getTransfers().isCrossInstitutionEnabled()) {
            throw ApiException.unprocessable("CROSS_INSTITUTION_NOT_AVAILABLE",
                    "Sending to another institution is coming soon");
        }
        checkLimit(sender, amount);

        from.debit(amount);
        to.credit(amount);

        String reference = References.newReference("WL");
        Member recipient = to.getMember();
        String recipientName = displayName != null ? displayName : recipient.getFullName();
        String note = req.note() == null || req.note().isBlank() ? null : req.note().trim();

        ledger.entry(reference, "TRANSFER", "Transfer " + from.getAccountNumber() + " to " + to.getAccountNumber())
                .debit(from.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                .credit(to.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                .post();

        Instant now = Instant.now();
        transactions.save(TransactionRecord.builder()
                .memberId(sender.getId()).accountId(from.getId())
                .direction(TransactionRecord.Direction.OUT).type(outType)
                .amount(amount).balanceAfter(from.getBalance())
                .counterparty(recipientName)
                .description(note != null ? note : "Sent to " + recipientName)
                .reference(reference).createdAt(now).build());
        transactions.save(TransactionRecord.builder()
                .memberId(recipient.getId()).accountId(to.getId())
                .direction(TransactionRecord.Direction.IN).type(TransactionRecord.Type.TRANSFER_IN)
                .amount(amount).balanceAfter(to.getBalance())
                .counterparty(sender.getFullName())
                .description(note != null ? note : "From " + sender.getFullName())
                .reference(reference).createdAt(now).build());

        notifier.smsAfterCommit(sender.getPhone(), "Woolu: you sent " + Money.format(amount) + " to "
                + recipientName + ". Ref " + reference + ". Balance " + Money.format(from.getBalance()) + ".");
        notifier.smsAfterCommit(recipient.getPhone(), "Woolu: you received " + Money.format(amount) + " from "
                + sender.getFullName() + ". Ref " + reference + ".");

        return new TransferDtos.TransferReceipt(reference, amount, BigDecimal.ZERO.setScale(2), from.getId(),
                from.getInstitution().getName() + " · " + from.getName(), from.getBalance(),
                recipientName, to.getInstitution().getName(), now);
    }

    private UUID resolveDestination(TransferDtos.TransferRequest req) {
        boolean byPhone = req.toPhone() != null && !req.toPhone().isBlank();
        boolean byAccount = req.toAccountNumber() != null && !req.toAccountNumber().isBlank();
        if (byPhone == byAccount) {
            throw ApiException.badRequest("RECIPIENT_REQUIRED", "Give either a phone number or an account number");
        }
        if (byAccount) {
            String number = req.toAccountNumber().replaceAll("\\s", "");
            if (!AccountNumbers.isValid(number)) {
                throw ApiException.badRequest("INVALID_ACCOUNT_NUMBER", "Check the account number");
            }
            return accounts.findByAccountNumber(number)
                    .map(Account::getId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPIENT_NOT_FOUND", "Account not found"));
        }
        Member recipient = members.findByPhone(Phones.normalize(req.toPhone()))
                .filter(m -> m.getStatus() == Member.Status.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPIENT_NOT_FOUND",
                        "No Woolu member uses this number"));
        return accounts.findActiveByMemberAndType(recipient.getId(), Account.Type.SAVINGS).stream()
                .findFirst()
                .map(Account::getId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPIENT_NOT_FOUND",
                        "This member has no account that can receive money"));
    }

    private void checkLimit(Member sender, BigDecimal amount) {
        BigDecimal limit = sender.getKycTier() >= 2
                ? props.getLimits().getTier2PerTransaction()
                : props.getLimits().getTier1PerTransaction();
        if (amount.compareTo(limit) > 0) {
            throw ApiException.unprocessable("LIMIT_EXCEEDED",
                    "The most you can send at once is " + Money.format(limit) + ". Verify your ID to raise it.");
        }
    }
}

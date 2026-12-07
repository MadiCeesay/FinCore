package com.woolu.payment;

import com.woolu.account.Account;
import com.woolu.account.AccountLocker;
import com.woolu.common.ApiException;
import com.woolu.common.Money;
import com.woolu.common.Notifier;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.LedgerService;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Credits the member once a provider confirms. Safe to call twice for the same payment. */
@Service
public class PaymentCompletionService {

    private final PaymentIntentRepository intents;
    private final AccountLocker locker;
    private final LedgerService ledger;
    private final TransactionRepository transactions;
    private final Notifier notifier;

    public PaymentCompletionService(PaymentIntentRepository intents, AccountLocker locker, LedgerService ledger,
                                    TransactionRepository transactions, Notifier notifier) {
        this.intents = intents;
        this.locker = locker;
        this.ledger = ledger;
        this.transactions = transactions;
        this.notifier = notifier;
    }

    @Transactional
    public PaymentIntent complete(String reference, String providerReference) {
        PaymentIntent intent = intents.findByReferenceForUpdate(reference)
                .orElseThrow(() -> ApiException.notFound("Payment"));
        if (intent.getStatus() != PaymentIntent.Status.PENDING) {
            return intent;
        }
        Account account = locker.lock(intent.getAccountId());
        if (!account.isActive() || !account.holdsMoney()) {
            intent.setStatus(PaymentIntent.Status.FAILED);
            return intent;
        }
        account.credit(intent.getAmount());

        boolean contribution = account.getType() == Account.Type.OSUSU;
        if (contribution && account.getNextDueDate() != null && account.getNextDueAmount() != null
                && intent.getAmount().compareTo(account.getNextDueAmount()) >= 0) {
            account.setNextDueDate(account.getNextDueDate().plusWeeks(1));
        }

        String providerName = intent.getProvider().name();
        ledger.entry(intent.getReference(), "MOBILE_MONEY_DEPOSIT", providerName + " deposit " + intent.getReference())
                .debit(null, GlCodes.MOBILE_MONEY_CLEARING + providerName, intent.getAmount())
                .credit(account.getId(), GlCodes.MEMBER_DEPOSITS, intent.getAmount())
                .post();

        transactions.save(TransactionRecord.builder()
                .memberId(intent.getMemberId()).accountId(account.getId())
                .direction(TransactionRecord.Direction.IN)
                .type(contribution ? TransactionRecord.Type.CONTRIBUTION : TransactionRecord.Type.DEPOSIT)
                .amount(intent.getAmount()).balanceAfter(account.getBalance())
                .counterparty(displayName(intent.getProvider()))
                .description((contribution ? "Contribution via " : "Deposit via ") + displayName(intent.getProvider()))
                .reference(intent.getReference()).build());

        intent.setStatus(PaymentIntent.Status.COMPLETED);
        intent.setProviderReference(providerReference);
        intent.setCompletedAt(Instant.now());

        notifier.smsAfterCommit(account.getMember().getPhone(), "Woolu: " + Money.format(intent.getAmount())
                + " added to " + account.getName() + ". Ref " + intent.getReference() + ".");
        return intent;
    }

    @Transactional
    public PaymentIntent fail(String reference, String providerReference) {
        PaymentIntent intent = intents.findByReferenceForUpdate(reference)
                .orElseThrow(() -> ApiException.notFound("Payment"));
        if (intent.getStatus() == PaymentIntent.Status.PENDING) {
            intent.setStatus(PaymentIntent.Status.FAILED);
            intent.setProviderReference(providerReference);
            intent.setCompletedAt(Instant.now());
        }
        return intent;
    }

    static String displayName(PaymentIntent.Provider provider) {
        return switch (provider) {
            case WAVE -> "Wave";
            case QMONEY -> "QMoney";
            case AFRIMONEY -> "Afrimoney";
        };
    }
}

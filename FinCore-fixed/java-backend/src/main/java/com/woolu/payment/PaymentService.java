package com.woolu.payment;

import com.woolu.account.Account;
import com.woolu.account.AccountService;
import com.woolu.common.ApiException;
import com.woolu.common.IdempotencyService;
import com.woolu.common.Money;
import com.woolu.common.Phones;
import com.woolu.common.References;
import com.woolu.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class PaymentService {

    private final AccountService accounts;
    private final PaymentIntentRepository intents;
    private final MobileMoneyGateway gateway;
    private final PaymentCompletionService completion;
    private final IdempotencyService idempotency;
    private final AppProperties props;

    public PaymentService(AccountService accounts, PaymentIntentRepository intents, MobileMoneyGateway gateway,
                          PaymentCompletionService completion, IdempotencyService idempotency, AppProperties props) {
        this.accounts = accounts;
        this.intents = intents;
        this.gateway = gateway;
        this.completion = completion;
        this.idempotency = idempotency;
        this.props = props;
    }

    @Transactional
    public PaymentDtos.DepositResponse startDeposit(UUID memberId, String idempotencyKey, PaymentDtos.DepositRequest req) {
        BigDecimal amount = Money.normalize(req.amount());
        String phone = Phones.normalize(req.phone());
        String fingerprint = "deposit|" + req.accountId() + "|" + req.provider() + "|" + phone + "|" + amount.toPlainString();
        return idempotency.run(memberId, idempotencyKey, fingerprint, PaymentDtos.DepositResponse.class, () -> {
            Account account = accounts.requireOwned(memberId, req.accountId());
            if (!account.holdsMoney() || !account.isActive()) {
                throw ApiException.unprocessable("ACCOUNT_CANNOT_RECEIVE", "Money can't be added to this account");
            }
            PaymentIntent intent = new PaymentIntent();
            intent.setReference(References.newReference("DP"));
            intent.setMemberId(memberId);
            intent.setAccountId(account.getId());
            intent.setProvider(req.provider());
            intent.setPayerPhone(phone);
            intent.setAmount(amount);
            intents.saveAndFlush(intent);

            MobileMoneyGateway.Initiation started = gateway.initiate(intent);
            intent.setProviderReference(started.providerReference());

            if (props.getPayments().isSandboxAutoComplete()) {
                intent = completion.complete(intent.getReference(), started.providerReference());
            }
            return new PaymentDtos.DepositResponse(intent.getReference(), intent.getStatus().name(), amount,
                    req.provider().name(), started.checkoutUrl(),
                    intent.getStatus() == PaymentIntent.Status.COMPLETED ? "Money added" : started.message());
        });
    }

    @Transactional(readOnly = true)
    public PaymentDtos.DepositResponse status(UUID memberId, String reference) {
        PaymentIntent intent = intents.findByReference(reference)
                .filter(i -> i.getMemberId().equals(memberId))
                .orElseThrow(() -> ApiException.notFound("Payment"));
        return new PaymentDtos.DepositResponse(intent.getReference(), intent.getStatus().name(), intent.getAmount(),
                intent.getProvider().name(), null, null);
    }
}

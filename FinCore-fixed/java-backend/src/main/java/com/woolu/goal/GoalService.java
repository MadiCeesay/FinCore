package com.woolu.goal;

import com.woolu.account.Account;
import com.woolu.account.AccountLocker;
import com.woolu.account.AccountNumbers;
import com.woolu.account.AccountRepository;
import com.woolu.account.AccountService;
import com.woolu.auth.PinVerifier;
import com.woolu.common.ApiException;
import com.woolu.common.IdempotencyService;
import com.woolu.common.Money;
import com.woolu.common.References;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.LedgerService;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GoalService {

    private static final int MAX_GOALS = 10;

    private final AccountService accountService;
    private final AccountRepository accounts;
    private final AccountNumbers accountNumbers;
    private final SavingsGoalRepository goals;
    private final AccountLocker locker;
    private final LedgerService ledger;
    private final TransactionRepository transactions;
    private final IdempotencyService idempotency;
    private final PinVerifier pins;
    private final TransactionTemplate tx;

    public GoalService(AccountService accountService, AccountRepository accounts, AccountNumbers accountNumbers,
                       SavingsGoalRepository goals, AccountLocker locker, LedgerService ledger,
                       TransactionRepository transactions, IdempotencyService idempotency, PinVerifier pins,
                       TransactionTemplate tx) {
        this.accountService = accountService;
        this.accounts = accounts;
        this.accountNumbers = accountNumbers;
        this.goals = goals;
        this.locker = locker;
        this.ledger = ledger;
        this.transactions = transactions;
        this.idempotency = idempotency;
        this.pins = pins;
        this.tx = tx;
    }

    @Transactional(readOnly = true)
    public GoalDtos.GoalsOverview list(UUID memberId) {
        List<GoalDtos.GoalView> views = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Account account : accounts.findActiveByMemberAndType(memberId, Account.Type.GOAL)) {
            SavingsGoal goal = goals.findById(account.getId()).orElse(null);
            if (goal == null) {
                continue;
            }
            views.add(view(account, goal));
            total = total.add(account.getBalance());
        }
        return new GoalDtos.GoalsOverview(total, views);
    }

    @Transactional
    public GoalDtos.GoalView create(UUID memberId, GoalDtos.CreateGoal req) {
        Account funding = accountService.requireOwned(memberId, req.fundingAccountId());
        if (funding.getType() != Account.Type.SAVINGS || !funding.isActive()) {
            throw ApiException.unprocessable("ACCOUNT_CANNOT_SEND", "Goals are funded from an active savings account");
        }
        if (accounts.findActiveByMemberAndType(memberId, Account.Type.GOAL).size() >= MAX_GOALS) {
            throw ApiException.unprocessable("TOO_MANY_GOALS", "You can have up to " + MAX_GOALS + " goals");
        }
        BigDecimal target = Money.normalize(req.targetAmount());
        Account account = accounts.save(new Account(accountNumbers.next(), funding.getMember(), funding.getInstitution(),
                Account.Type.GOAL, req.name().trim()));
        SavingsGoal goal = new SavingsGoal(account.getId(), target, req.targetDate());
        if (req.autoSaveAmount() != null) {
            goal.setAutoSaveAmount(Money.normalize(req.autoSaveAmount()));
            goal.setAutoSaveWeekday(req.autoSaveWeekday() == null ? 5 : req.autoSaveWeekday());
        }
        goals.save(goal);
        return view(account, goal);
    }

    public GoalDtos.MoveReceipt deposit(UUID memberId, String key, UUID goalId, GoalDtos.MoveMoney req) {
        return move(memberId, key, goalId, req, true);
    }

    public GoalDtos.MoveReceipt withdraw(UUID memberId, String key, UUID goalId, GoalDtos.MoveMoney req) {
        return move(memberId, key, goalId, req, false);
    }

    private GoalDtos.MoveReceipt move(UUID memberId, String key, UUID goalId, GoalDtos.MoveMoney req, boolean intoGoal) {
        pins.verify(memberId, req.pin());
        BigDecimal amount = Money.normalize(req.amount());
        String fingerprint = (intoGoal ? "goal-in|" : "goal-out|") + goalId + "|" + req.accountId() + "|" + amount.toPlainString();
        return tx.execute(status -> idempotency.run(memberId, key, fingerprint, GoalDtos.MoveReceipt.class, () -> {
            Map<UUID, Account> locked = locker.lockAll(goalId, req.accountId());
            Account goal = locked.get(goalId);
            Account savings = locked.get(req.accountId());
            if (goal == null || savings == null || goalId.equals(req.accountId())
                    || !goal.getMember().getId().equals(memberId) || !savings.getMember().getId().equals(memberId)
                    || goal.getType() != Account.Type.GOAL) {
                throw ApiException.notFound("Account");
            }
            if (savings.getType() != Account.Type.SAVINGS || !savings.isActive() || !goal.isActive()) {
                throw ApiException.unprocessable("ACCOUNT_CANNOT_SEND", "Use an active savings account");
            }
            if (!goal.getInstitution().getId().equals(savings.getInstitution().getId())) {
                throw ApiException.unprocessable("DIFFERENT_INSTITUTION", "Use a savings account at the same institution");
            }
            Account from = intoGoal ? savings : goal;
            Account to = intoGoal ? goal : savings;
            from.debit(amount);
            to.credit(amount);

            String reference = References.newReference("GL");
            ledger.entry(reference, intoGoal ? "GOAL_SAVE" : "GOAL_WITHDRAW", (intoGoal ? "Save to " : "Withdraw from ") + goal.getName())
                    .debit(from.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                    .credit(to.getId(), GlCodes.MEMBER_DEPOSITS, amount)
                    .post();
            Instant now = Instant.now();
            TransactionRecord.Type type = intoGoal ? TransactionRecord.Type.GOAL_SAVE : TransactionRecord.Type.GOAL_WITHDRAW;
            transactions.save(TransactionRecord.builder()
                    .memberId(memberId).accountId(savings.getId())
                    .direction(intoGoal ? TransactionRecord.Direction.OUT : TransactionRecord.Direction.IN).type(type)
                    .amount(amount).balanceAfter(savings.getBalance()).counterparty(goal.getName())
                    .description((intoGoal ? "Saved to " : "Moved from ") + goal.getName())
                    .reference(reference).createdAt(now).build());
            return new GoalDtos.MoveReceipt(reference, amount, goal.getBalance(), savings.getBalance(), now);
        }));
    }

    private GoalDtos.GoalView view(Account account, SavingsGoal goal) {
        int percent = account.getBalance()
                .multiply(BigDecimal.valueOf(100))
                .divide(goal.getTargetAmount(), 0, RoundingMode.DOWN)
                .min(BigDecimal.valueOf(100)).intValue();
        return new GoalDtos.GoalView(account.getId(), account.getName(), account.getBalance(), goal.getTargetAmount(),
                percent, goal.getTargetDate(), goal.getAutoSaveAmount(), goal.getAutoSaveWeekday(),
                account.getInstitution().getName());
    }
}

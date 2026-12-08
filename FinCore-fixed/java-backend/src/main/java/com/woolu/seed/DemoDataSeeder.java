package com.woolu.seed;

import com.woolu.account.Account;
import com.woolu.account.AccountNumbers;
import com.woolu.account.AccountRepository;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.LedgerService;
import com.woolu.loan.LoanInstallment;
import com.woolu.loan.LoanInstallmentRepository;
import com.woolu.member.Institution;
import com.woolu.member.InstitutionRepository;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import com.woolu.common.References;
import com.woolu.goal.SavingsGoal;
import com.woolu.goal.SavingsGoalRepository;
import com.woolu.merchant.Merchant;
import com.woolu.merchant.MerchantRepository;
import com.woolu.osusu.OsusuGroup;
import com.woolu.osusu.OsusuGroupRepository;
import com.woolu.osusu.OsusuPayout;
import com.woolu.osusu.OsusuPayoutRepository;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo data for development and demos only (SEED_DEMO_DATA=true). Never enable with real members.
 * Members: Awa Jallow +220 770 1234 and Lamin Sanneh +220 990 5566, both with PIN 2580.
 * Demo shop for scan to pay: code 48213.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "woolu", name = "seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_PIN = "2580";
    public static final String AWA_PHONE = "+2207701234";
    public static final String LAMIN_PHONE = "+2209905566";
    public static final String DEMO_SHOP_CODE = "48213";

    private final MemberRepository members;
    private final InstitutionRepository institutions;
    private final AccountRepository accounts;
    private final AccountNumbers accountNumbers;
    private final LoanInstallmentRepository installments;
    private final LedgerService ledger;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final OsusuGroupRepository osusuGroups;
    private final OsusuPayoutRepository osusuPayouts;
    private final SavingsGoalRepository goals;
    private final MerchantRepository merchants;
    private final TransactionRepository transactions;

    public DemoDataSeeder(MemberRepository members, InstitutionRepository institutions, AccountRepository accounts,
                          AccountNumbers accountNumbers, LoanInstallmentRepository installments, LedgerService ledger,
                          PasswordEncoder encoder, TransactionTemplate tx, OsusuGroupRepository osusuGroups,
                          OsusuPayoutRepository osusuPayouts, SavingsGoalRepository goals,
                          MerchantRepository merchants, TransactionRepository transactions) {
        this.members = members;
        this.institutions = institutions;
        this.accounts = accounts;
        this.accountNumbers = accountNumbers;
        this.installments = installments;
        this.ledger = ledger;
        this.encoder = encoder;
        this.tx = tx;
        this.osusuGroups = osusuGroups;
        this.osusuPayouts = osusuPayouts;
        this.goals = goals;
        this.merchants = merchants;
        this.transactions = transactions;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (members.findByPhone(AWA_PHONE).isEmpty()) {
            tx.executeWithoutResult(status -> seed());
            log.info("Demo data loaded: {} and {} (PIN {})", AWA_PHONE, LAMIN_PHONE, DEMO_PIN);
        }
        // Also runs on databases seeded before history existed, so a reset isn't needed.
        tx.executeWithoutResult(status -> members.findByPhone(AWA_PHONE).ifPresent(awa -> {
            if (!transactions.existsByMemberId(awa.getId())) {
                seedHistory(awa);
                log.info("Demo activity history added for {}", AWA_PHONE);
            }
        }));
    }

    private void seed() {
        Institution tcu = institutions.save(new Institution("Teachers' Credit Union", "TCU", Institution.Type.CREDIT_UNION));
        Institution osusu = institutions.save(new Institution("Market Women Osusu", "MWO", Institution.Type.SAVINGS_GROUP));

        Member awa = member(AWA_PHONE, "Awa Jallow", 2);
        Member lamin = member(LAMIN_PHONE, "Lamin Sanneh", 1);

        openSavings(awa, tcu, "Savings", new BigDecimal("18200.00"));
        Account contribution = openSavings(awa, osusu, "Weekly contribution", new BigDecimal("6000.00"));
        contribution = accounts.findById(contribution.getId()).orElseThrow();
        contribution.setNextDueAmount(new BigDecimal("500.00"));
        contribution.setNextDueDate(LocalDate.now().plusDays(5));
        openSavings(lamin, tcu, "Savings", new BigDecimal("5000.00"));

        openLoan(awa, tcu);

        // Savings goal for Awa at the credit union.
        Account goal = openAccount(awa, tcu, Account.Type.GOAL, "School fees for Binta", new BigDecimal("6200.00"));
        SavingsGoal settings = new SavingsGoal(goal.getId(), new BigDecimal("10000.00"), LocalDate.now().plusMonths(9));
        settings.setAutoSaveAmount(new BigDecimal("500.00"));
        settings.setAutoSaveWeekday(5);
        goals.save(settings);

        // The osusu group: settings, two more members and the payout order.
        osusuGroups.save(new OsusuGroup(osusu.getId(), new BigDecimal("500.00"), 7));
        Member fatou = member("+2207005511", "Fatou Ceesay", 1);
        Member isatou = member("+2207005522", "Isatou Sowe", 1);
        openSavings(fatou, osusu, "Weekly contribution", new BigDecimal("4500.00"));
        openSavings(isatou, osusu, "Weekly contribution", new BigDecimal("5000.00"));
        LocalDate today = LocalDate.now();
        osusuPayouts.save(new OsusuPayout(osusu.getId(), isatou.getId(), 1, today.minusDays(10), true));
        osusuPayouts.save(new OsusuPayout(osusu.getId(), fatou.getId(), 2, today.plusDays(4), false));
        osusuPayouts.save(new OsusuPayout(osusu.getId(), awa.getId(), 3, today.plusDays(32), false));

        // A demo shop that accepts scan to pay.
        Member shopOwner = member("+2207005533", "Ebrima Touray", 2);
        Account shopAccount = openSavings(shopOwner, tcu, "Bakoteh Mini Market", new BigDecimal("0.01"));
        merchants.save(new Merchant(DEMO_SHOP_CODE, "Bakoteh Mini Market", shopAccount.getId()));
    }

    private Member member(String phone, String name, int tier) {
        Member m = new Member(phone);
        m.setFullName(name);
        m.setKycTier(tier);
        m.setPinHash(encoder.encode(DEMO_PIN));
        return members.save(m);
    }

    private Account openSavings(Member member, Institution institution, String name, BigDecimal opening) {
        Account.Type type = institution.getType() == Institution.Type.SAVINGS_GROUP ? Account.Type.OSUSU : Account.Type.SAVINGS;
        return openAccount(member, institution, type, name, opening);
    }

    private Account openAccount(Member member, Institution institution, Account.Type type, String name, BigDecimal opening) {
        Account account = accounts.save(new Account(accountNumbers.next(), member, institution, type, name));
        account.credit(opening);
        ledger.entry(References.newReference("OB"), "OPENING_BALANCE", "Opening balance " + account.getAccountNumber())
                .debit(null, GlCodes.OPENING_BALANCES, opening)
                .credit(account.getId(), GlCodes.MEMBER_DEPOSITS, opening)
                .post();
        return account;
    }

    private void openLoan(Member member, Institution institution) {
        BigDecimal principal = new BigDecimal("15000.00");
        BigDecimal installment = new BigDecimal("1250.00");
        int paidCount = 5;

        Account loan = accounts.save(new Account(accountNumbers.next(), member, institution, Account.Type.LOAN, "Business loan"));
        loan.openLoan(principal);
        loan.reduceOutstanding(installment.multiply(BigDecimal.valueOf(paidCount)));
        ledger.entry(References.newReference("OB"), "OPENING_BALANCE", "Opening loan balance " + loan.getAccountNumber())
                .debit(loan.getId(), GlCodes.LOANS_RECEIVABLE, loan.getBalance())
                .credit(null, GlCodes.OPENING_BALANCES, loan.getBalance())
                .post();

        LocalDate today = LocalDate.now();
        LocalDate nextDue = today.getDayOfMonth() < 15 ? today.withDayOfMonth(15) : today.plusMonths(1).withDayOfMonth(15);
        LocalDate first = nextDue.minusMonths(paidCount);
        for (int i = 0; i < 12; i++) {
            LoanInstallment inst = new LoanInstallment(loan.getId(), i + 1, first.plusMonths(i), installment);
            if (i < paidCount) {
                inst.apply(installment);
            }
            installments.save(inst);
        }
    }

    /**
     * About two months of past activity for Awa, so the home screen, activity feed and insights
     * have something to show. This is the readable feed only; the balances come from the ledger above.
     */
    private void seedHistory(Member awa) {
        List<Account> mine = accounts.findAllForMember(awa.getId());
        Account savings = first(mine, Account.Type.SAVINGS);
        Account osusu = first(mine, Account.Type.OSUSU);
        Account goal = first(mine, Account.Type.GOAL);
        if (savings == null) {
            return;
        }
        var IN = TransactionRecord.Direction.IN;
        var OUT = TransactionRecord.Direction.OUT;
        history(awa, savings, IN, TransactionRecord.Type.DEPOSIT, "5000.00", "Wave", "Deposit from Wave", 58);
        history(awa, savings, OUT, TransactionRecord.Type.BILL_PAYMENT, "1000.00", "NAWEC", "NAWEC Cash Power", 55);
        history(awa, savings, OUT, TransactionRecord.Type.TRANSFER_OUT, "1500.00", "Lamin Sanneh", "Sent to Lamin Sanneh", 52);
        history(awa, osusu, IN, TransactionRecord.Type.CONTRIBUTION, "500.00", "QMoney", "Weekly osusu contribution", 49);
        history(awa, savings, OUT, TransactionRecord.Type.LOAN_REPAYMENT, "1250.00", "Teachers' Credit Union", "Loan repayment", 45);
        history(awa, savings, OUT, TransactionRecord.Type.BILL_PAYMENT, "100.00", "Africell", "Africell airtime", 40);
        history(awa, goal, IN, TransactionRecord.Type.GOAL_SAVE, "500.00", null, "Saved to School fees for Binta", 35);
        history(awa, savings, IN, TransactionRecord.Type.TRANSFER_IN, "2000.00", "Lamin Sanneh", "From Lamin Sanneh", 30);
        history(awa, savings, OUT, TransactionRecord.Type.MERCHANT_PAYMENT, "350.00", "Bakoteh Mini Market", "Paid Bakoteh Mini Market", 27);
        history(awa, savings, IN, TransactionRecord.Type.DEPOSIT, "3000.00", "Afrimoney", "Deposit from Afrimoney", 21);
        history(awa, savings, OUT, TransactionRecord.Type.BILL_PAYMENT, "750.00", "NAWEC", "NAWEC Water", 18);
        history(awa, savings, OUT, TransactionRecord.Type.LOAN_REPAYMENT, "1250.00", "Teachers' Credit Union", "Loan repayment", 15);
        history(awa, osusu, IN, TransactionRecord.Type.CONTRIBUTION, "500.00", "QMoney", "Weekly osusu contribution", 12);
        history(awa, savings, OUT, TransactionRecord.Type.TRANSFER_OUT, "800.00", "Fatou Ceesay", "Sent to Fatou Ceesay", 9);
        history(awa, savings, OUT, TransactionRecord.Type.BILL_PAYMENT, "1200.00", "Government of The Gambia", "Government fees", 6);
        history(awa, goal, IN, TransactionRecord.Type.GOAL_SAVE, "500.00", null, "Saved to School fees for Binta", 4);
        history(awa, savings, OUT, TransactionRecord.Type.MERCHANT_PAYMENT, "220.00", "Bakoteh Mini Market", "Paid Bakoteh Mini Market", 2);
        history(awa, savings, IN, TransactionRecord.Type.INTEREST, "45.50", "Teachers' Credit Union", "Savings interest", 1);
    }

    private static Account first(List<Account> list, Account.Type type) {
        return list.stream().filter(a -> a.getType() == type).findFirst().orElse(null);
    }

    private void history(Member member, Account account, TransactionRecord.Direction direction,
                         TransactionRecord.Type type, String amount, String counterparty, String description, int daysAgo) {
        if (account == null) {
            return;
        }
        transactions.save(TransactionRecord.builder()
                .memberId(member.getId()).accountId(account.getId())
                .direction(direction).type(type)
                .amount(new BigDecimal(amount))
                .counterparty(counterparty)
                .description(description)
                .reference(References.newReference("WL"))
                .createdAt(Instant.now().minus(Duration.ofDays(daysAgo)).minus(Duration.ofHours(daysAgo % 9)))
                .build());
    }
}

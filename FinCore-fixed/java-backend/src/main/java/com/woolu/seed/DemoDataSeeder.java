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
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Demo data for development and demos only (SEED_DEMO_DATA=true). Never enable with real members.
 * Members: Awa Jallow +220 770 1234 and Lamin Sanneh +220 990 5566, both with PIN 2580.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "woolu", name = "seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_PIN = "2580";
    public static final String AWA_PHONE = "+2207701234";
    public static final String LAMIN_PHONE = "+2209905566";

    private final MemberRepository members;
    private final InstitutionRepository institutions;
    private final AccountRepository accounts;
    private final AccountNumbers accountNumbers;
    private final LoanInstallmentRepository installments;
    private final LedgerService ledger;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;

    public DemoDataSeeder(MemberRepository members, InstitutionRepository institutions, AccountRepository accounts,
                          AccountNumbers accountNumbers, LoanInstallmentRepository installments, LedgerService ledger,
                          PasswordEncoder encoder, TransactionTemplate tx) {
        this.members = members;
        this.institutions = institutions;
        this.accounts = accounts;
        this.accountNumbers = accountNumbers;
        this.installments = installments;
        this.ledger = ledger;
        this.encoder = encoder;
        this.tx = tx;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (members.findByPhone(AWA_PHONE).isPresent()) {
            return;
        }
        tx.executeWithoutResult(status -> seed());
        log.info("Demo data loaded: {} and {} (PIN {})", AWA_PHONE, LAMIN_PHONE, DEMO_PIN);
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
}

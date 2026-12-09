package com.woolu;

import com.woolu.account.Account;
import com.woolu.account.AccountNumbers;
import com.woolu.account.AccountRepository;
import com.woolu.common.ApiException;
import com.woolu.common.References;
import com.woolu.ledger.GlCodes;
import com.woolu.ledger.JournalEntryRepository;
import com.woolu.ledger.LedgerService;
import com.woolu.member.Institution;
import com.woolu.member.InstitutionRepository;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import com.woolu.transfer.TransferDtos;
import com.woolu.transfer.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Ten transfers of D 3,000 race against a D 10,000 balance: exactly three may succeed. */
@SpringBootTest
@ActiveProfiles("test")
class TransferConcurrencyTest {

    @Autowired TransferService transfers;
    @Autowired AccountRepository accounts;
    @Autowired AccountNumbers accountNumbers;
    @Autowired MemberRepository members;
    @Autowired InstitutionRepository institutions;
    @Autowired LedgerService ledger;
    @Autowired JournalEntryRepository journal;
    @Autowired PasswordEncoder encoder;
    @Autowired TransactionTemplate tx;

    @Test
    void concurrentTransfersNeverOverdraw() throws Exception {
        UUID[] ids = tx.execute(status -> {
            Institution tcu = institutions.findByShortCode("TCU").orElseThrow();
            Account from = open(member("+2205550001", "Race Sender"), tcu, new BigDecimal("10000.00"));
            Account to = open(member("+2205550002", "Race Receiver"), tcu, new BigDecimal("0.01"));
            return new UUID[]{from.getId(), to.getId(), from.getMember().getId()};
        });
        UUID fromId = ids[0];
        UUID toId = ids[1];
        UUID senderId = ids[2];

        int attempts = 10;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            String key = "race-" + i;
            results.add(pool.submit(() -> {
                start.await();
                try {
                    transfers.transfer(senderId, key, new TransferDtos.TransferRequest(
                            fromId, "5550002", null, new BigDecimal("3000"), null, "2580"));
                    return true;
                } catch (ApiException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Boolean> f : results) {
            if (f.get(60, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();

        assertThat(succeeded).isEqualTo(3);
        assertThat(accounts.findById(fromId).orElseThrow().getBalance()).isEqualByComparingTo("1000.00");
        assertThat(accounts.findById(toId).orElseThrow().getBalance()).isEqualByComparingTo("9000.01");
        assertThat(journal.netCreditForAccount(fromId)).isEqualByComparingTo("1000.00");
        assertThat(journal.totalImbalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private Member member(String phone, String name) {
        Member m = new Member(phone);
        m.setFullName(name);
        m.setKycTier(2);
        m.setPinHash(encoder.encode("2580"));
        return members.save(m);
    }

    private Account open(Member member, Institution institution, BigDecimal opening) {
        Account account = accounts.save(new Account(accountNumbers.next(), member, institution, Account.Type.SAVINGS, "Savings"));
        account.credit(opening);
        ledger.entry(References.newReference("OB"), "OPENING_BALANCE", "test opening")
                .debit(null, GlCodes.OPENING_BALANCES, opening)
                .credit(account.getId(), GlCodes.MEMBER_DEPOSITS, opening)
                .post();
        return account;
    }
}

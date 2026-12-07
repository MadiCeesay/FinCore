package com.woolu.osusu;

import com.woolu.account.Account;
import com.woolu.account.AccountRepository;
import com.woolu.common.ApiException;
import com.woolu.member.Institution;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Read side of a savings group: members, who has paid this round, and the payout order. */
@Service
@Transactional(readOnly = true)
public class OsusuService {

    private final AccountRepository accounts;
    private final OsusuGroupRepository groups;
    private final OsusuPayoutRepository payouts;
    private final MemberRepository members;
    private final TransactionRepository transactions;

    public OsusuService(AccountRepository accounts, OsusuGroupRepository groups, OsusuPayoutRepository payouts,
                        MemberRepository members, TransactionRepository transactions) {
        this.accounts = accounts;
        this.groups = groups;
        this.payouts = payouts;
        this.members = members;
        this.transactions = transactions;
    }

    public record PayoutView(int seq, String name, LocalDate date, String status, boolean you) {
    }

    public record GroupView(UUID institutionId, String name, UUID myAccountId, BigDecimal contributionAmount,
                            int frequencyDays, int memberCount, int paidThisRound, BigDecimal potThisRound,
                            LocalDate myNextDueDate, List<PayoutView> payoutOrder) {
    }

    public List<GroupView> myGroups(UUID memberId) {
        List<GroupView> result = new ArrayList<>();
        for (Account account : accounts.findActiveByMemberAndType(memberId, Account.Type.OSUSU)) {
            result.add(build(memberId, account));
        }
        return result;
    }

    public GroupView group(UUID memberId, UUID institutionId) {
        return accounts.findActiveByMemberAndType(memberId, Account.Type.OSUSU).stream()
                .filter(a -> a.getInstitution().getId().equals(institutionId))
                .findFirst()
                .map(a -> build(memberId, a))
                .orElseThrow(() -> ApiException.notFound("Group"));
    }

    private GroupView build(UUID memberId, Account mine) {
        Institution institution = mine.getInstitution();
        OsusuGroup settings = groups.findById(institution.getId()).orElse(null);
        BigDecimal contribution = settings != null ? settings.getContributionAmount() : mine.getNextDueAmount();
        int frequency = settings != null ? settings.getFrequencyDays() : 7;

        List<Account> groupAccounts = accounts.findOsusuAccountsOfInstitution(institution.getId());
        Set<UUID> accountIds = groupAccounts.stream().map(Account::getId).collect(Collectors.toSet());
        Instant roundStart = Instant.now().minus(frequency, ChronoUnit.DAYS);
        Set<UUID> paid = accountIds.isEmpty() ? Set.of() : transactions
                .findByAccountIdInAndTypeAndCreatedAtAfter(accountIds, TransactionRecord.Type.CONTRIBUTION, roundStart)
                .stream().map(TransactionRecord::getAccountId).collect(Collectors.toSet());
        BigDecimal pot = contribution == null ? null : contribution.multiply(BigDecimal.valueOf(groupAccounts.size()));

        List<OsusuPayout> order = payouts.findByInstitutionIdOrderBySeq(institution.getId());
        Map<UUID, String> names = new HashMap<>();
        for (Member m : members.findAllById(order.stream().map(OsusuPayout::getMemberId).toList())) {
            names.put(m.getId(), m.getFullName());
        }
        boolean nextMarked = false;
        List<PayoutView> views = new ArrayList<>();
        for (OsusuPayout p : order) {
            String status;
            if (p.isPaidOut()) {
                status = "PAID_OUT";
            } else if (!nextMarked) {
                status = "NEXT";
                nextMarked = true;
            } else {
                status = "UPCOMING";
            }
            boolean you = p.getMemberId().equals(memberId);
            views.add(new PayoutView(p.getSeq(), you ? "You" : names.getOrDefault(p.getMemberId(), "Member"),
                    p.getPayoutDate(), status, you));
        }
        return new GroupView(institution.getId(), institution.getName(), mine.getId(), contribution, frequency,
                groupAccounts.size(), paid.size(), pot, mine.getNextDueDate(), views);
    }
}

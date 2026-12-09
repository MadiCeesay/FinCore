package com.woolu.account;

import com.woolu.common.ApiException;
import com.woolu.common.Phones;
import com.woolu.loan.LoanInstallment;
import com.woolu.loan.LoanInstallmentRepository;
import com.woolu.member.Institution;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accounts;
    private final MemberRepository members;
    private final LoanInstallmentRepository installments;

    public AccountService(AccountRepository accounts, MemberRepository members, LoanInstallmentRepository installments) {
        this.accounts = accounts;
        this.members = members;
        this.installments = installments;
    }

    public AccountDtos.AccountsOverview overview(UUID memberId) {
        List<AccountDtos.AccountView> views = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal owed = BigDecimal.ZERO;
        for (Account account : accounts.findAllForMember(memberId)) {
            if (account.getStatus() == Account.Status.CLOSED) {
                continue;
            }
            views.add(toView(account));
            if (account.holdsMoney()) {
                total = total.add(account.getBalance());
            } else {
                owed = owed.add(account.getBalance());
            }
        }
        return new AccountDtos.AccountsOverview(total, owed, "GMD", views);
    }

    public AccountDtos.AccountView get(UUID memberId, UUID accountId) {
        return toView(requireOwned(memberId, accountId));
    }

    public AccountDtos.MeView me(UUID memberId) {
        Member member = members.findById(memberId).orElseThrow(() -> ApiException.notFound("Member"));
        Map<UUID, AccountDtos.InstitutionView> institutions = new LinkedHashMap<>();
        for (Account account : accounts.findAllForMember(memberId)) {
            Institution i = account.getInstitution();
            institutions.putIfAbsent(i.getId(), AccountDtos.InstitutionView.of(i));
        }
        return new AccountDtos.MeView(member.getId(), member.getPhone(), member.getFullName(), member.getKycTier(),
                new ArrayList<>(institutions.values()));
    }

    public AccountDtos.RecipientView lookupRecipient(String rawPhone) {
        String phone = Phones.normalize(rawPhone);
        Member member = members.findByPhone(phone)
                .filter(m -> m.getStatus() == Member.Status.ACTIVE && m.getFullName() != null)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPIENT_NOT_FOUND",
                        "No Woolu member uses this number"));
        Account primary = accounts.findActiveByMemberAndType(member.getId(), Account.Type.SAVINGS).stream()
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPIENT_NOT_FOUND",
                        "This member has no account that can receive money"));
        return new AccountDtos.RecipientView(member.getFullName(), member.getPhone(), primary.getInstitution().getName());
    }

    /** Loads an account and checks it belongs to the member. Answers 404 either way, so ids can't be probed. */
    public Account requireOwned(UUID memberId, UUID accountId) {
        Account account = accounts.findById(accountId).orElseThrow(() -> ApiException.notFound("Account"));
        if (!account.getMember().getId().equals(memberId)) {
            throw ApiException.notFound("Account");
        }
        return account;
    }

    AccountDtos.AccountView toView(Account a) {
        LocalDate dueDate = a.getNextDueDate();
        BigDecimal dueAmount = a.getNextDueAmount();
        if (a.getType() == Account.Type.LOAN) {
            LoanInstallment next = installments.findByLoanAccountIdOrderBySeq(a.getId()).stream()
                    .filter(i -> i.getStatus() != LoanInstallment.Status.PAID)
                    .findFirst().orElse(null);
            dueDate = next == null ? null : next.getDueDate();
            dueAmount = next == null ? null : next.remaining();
        }
        return new AccountDtos.AccountView(a.getId(), a.getAccountNumber(), a.getType().name(), a.getName(),
                a.getBalance(), a.getCurrency(), a.getStatus().name(),
                AccountDtos.InstitutionView.of(a.getInstitution()), dueDate, dueAmount);
    }
}

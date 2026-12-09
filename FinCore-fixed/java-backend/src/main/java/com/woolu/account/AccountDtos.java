package com.woolu.account;

import com.woolu.member.Institution;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AccountDtos {

    private AccountDtos() {
    }

    public record InstitutionView(UUID id, String name, String shortCode, String type) {
        public static InstitutionView of(Institution i) {
            return new InstitutionView(i.getId(), i.getName(), i.getShortCode(), i.getType().name());
        }
    }

    public record AccountView(UUID id, String accountNumber, String type, String name, BigDecimal balance,
                              String currency, String status, InstitutionView institution,
                              LocalDate nextDueDate, BigDecimal nextDueAmount) {
    }

    /** totalBalance adds up savings and osusu only; loans are what the member owes. */
    public record AccountsOverview(BigDecimal totalBalance, BigDecimal totalOwed, String currency,
                                   List<AccountView> accounts) {
    }

    public record MeView(UUID id, String phone, String fullName, int kycTier, List<InstitutionView> institutions) {
    }

    public record RecipientView(String fullName, String phone, String institutionName) {
    }
}

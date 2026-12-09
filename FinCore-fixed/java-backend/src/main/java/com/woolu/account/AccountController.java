package com.woolu.account;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Accounts")
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @Operation(summary = "The signed-in member and their institutions")
    @GetMapping("/me")
    public AccountDtos.MeView me(@AuthenticationPrincipal Jwt jwt) {
        return accounts.me(CurrentMember.id(jwt));
    }

    @Operation(summary = "Home screen: all accounts and the total balance")
    @GetMapping("/accounts")
    public AccountDtos.AccountsOverview overview(@AuthenticationPrincipal Jwt jwt) {
        return accounts.overview(CurrentMember.id(jwt));
    }

    @GetMapping("/accounts/{accountId}")
    public AccountDtos.AccountView account(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountId) {
        return accounts.get(CurrentMember.id(jwt), accountId);
    }

    @Operation(summary = "Find who a phone number belongs to before sending money")
    @GetMapping("/recipients/lookup")
    public AccountDtos.RecipientView lookup(@RequestParam String phone) {
        return accounts.lookupRecipient(phone);
    }
}

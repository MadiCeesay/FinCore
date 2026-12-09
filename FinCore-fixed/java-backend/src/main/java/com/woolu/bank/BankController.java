package com.woolu.bank;

import com.woolu.auth.CurrentMember;
import com.woolu.common.ApiException;
import com.woolu.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bank links. No bank is connected yet, so links are recorded as PENDING_PARTNER and transfers are refused.
 * Partner banks are configured in woolu.banks.partners (code -> display name).
 */
@Tag(name = "Bank")
@RestController
@RequestMapping("/api/v1/banks")
public class BankController {

    private static final int MAX_LINKS = 3;

    private final BankLinkRepository links;
    private final AppProperties props;

    public BankController(BankLinkRepository links, AppProperties props) {
        this.links = links;
        this.props = props;
    }

    public record Partner(String code, String name) {
    }

    public record LinkView(UUID id, String bankCode, String bankName, String accountMask, String status) {
    }

    public record LinkRequest(@NotBlank String bankCode,
                              @NotBlank @Pattern(regexp = "\\d{4}", message = "Give the last 4 digits") String last4) {
    }

    @Operation(summary = "Banks Woolu can link to (empty until partnerships are signed)")
    @GetMapping("/partners")
    public List<Partner> partners() {
        return props.getBanks().getPartners().entrySet().stream()
                .map(e -> new Partner(e.getKey(), e.getValue())).toList();
    }

    @GetMapping("/links")
    @Transactional(readOnly = true)
    public List<LinkView> myLinks(@AuthenticationPrincipal Jwt jwt) {
        return links.findByMemberIdAndStatusNotOrderByCreatedAt(CurrentMember.id(jwt), BankLink.Status.REMOVED)
                .stream().map(this::view).toList();
    }

    @Operation(summary = "Ask to link a bank account; stays PENDING_PARTNER until the bank is connected")
    @PostMapping("/links")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public LinkView link(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LinkRequest request) {
        UUID memberId = CurrentMember.id(jwt);
        Map<String, String> partners = props.getBanks().getPartners();
        if (!partners.containsKey(request.bankCode())) {
            throw ApiException.unprocessable("BANK_NOT_AVAILABLE", "This bank can't be linked yet");
        }
        if (links.findByMemberIdAndStatusNotOrderByCreatedAt(memberId, BankLink.Status.REMOVED).size() >= MAX_LINKS) {
            throw ApiException.unprocessable("TOO_MANY_BANK_LINKS", "You can link up to " + MAX_LINKS + " bank accounts");
        }
        BankLink link = new BankLink();
        link.setMemberId(memberId);
        link.setBankCode(request.bankCode());
        link.setAccountMask("••••" + request.last4());
        return view(links.save(link));
    }

    @Operation(summary = "Bank transfers: not available until a bank partner is connected")
    @PostMapping("/transfers")
    public void transfer() {
        throw ApiException.unprocessable("BANK_TRANSFERS_NOT_AVAILABLE", "Bank transfers are coming soon");
    }

    private LinkView view(BankLink l) {
        return new LinkView(l.getId(), l.getBankCode(), props.getBanks().getPartners().getOrDefault(l.getBankCode(), l.getBankCode()),
                l.getAccountMask(), l.getStatus().name());
    }
}

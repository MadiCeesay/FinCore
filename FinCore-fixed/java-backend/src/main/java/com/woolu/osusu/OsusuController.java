package com.woolu.osusu;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Contributions are paid with POST /deposits/mobile-money into the member's osusu account. */
@Tag(name = "Osusu")
@RestController
@RequestMapping("/api/v1/osusu")
public class OsusuController {

    private final OsusuService osusu;

    public OsusuController(OsusuService osusu) {
        this.osusu = osusu;
    }

    @Operation(summary = "The savings groups the member belongs to")
    @GetMapping
    public List<OsusuService.GroupView> myGroups(@AuthenticationPrincipal Jwt jwt) {
        return osusu.myGroups(CurrentMember.id(jwt));
    }

    @Operation(summary = "One group: who has paid this round and the payout order")
    @GetMapping("/{institutionId}")
    public OsusuService.GroupView group(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID institutionId) {
        return osusu.group(CurrentMember.id(jwt), institutionId);
    }
}

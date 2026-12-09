package com.woolu.goal;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Save")
@RestController
@RequestMapping("/api/v1/goals")
public class GoalController {

    private final GoalService goals;

    public GoalController(GoalService goals) {
        this.goals = goals;
    }

    @Operation(summary = "Savings goals and the total saved in them")
    @GetMapping
    public GoalDtos.GoalsOverview list(@AuthenticationPrincipal Jwt jwt) {
        return goals.list(CurrentMember.id(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalDtos.GoalView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GoalDtos.CreateGoal request) {
        return goals.create(CurrentMember.id(jwt), request);
    }

    @Operation(summary = "Move money from a savings account into the goal")
    @PostMapping("/{goalId}/deposits")
    public GoalDtos.MoveReceipt deposit(@AuthenticationPrincipal Jwt jwt,
                                        @RequestHeader("Idempotency-Key") String idempotencyKey,
                                        @PathVariable UUID goalId, @Valid @RequestBody GoalDtos.MoveMoney request) {
        return goals.deposit(CurrentMember.id(jwt), idempotencyKey, goalId, request);
    }

    @Operation(summary = "Move money from the goal back to a savings account")
    @PostMapping("/{goalId}/withdrawals")
    public GoalDtos.MoveReceipt withdraw(@AuthenticationPrincipal Jwt jwt,
                                         @RequestHeader("Idempotency-Key") String idempotencyKey,
                                         @PathVariable UUID goalId, @Valid @RequestBody GoalDtos.MoveMoney request) {
        return goals.withdraw(CurrentMember.id(jwt), idempotencyKey, goalId, request);
    }
}

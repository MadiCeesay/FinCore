package com.woolu.goal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class GoalDtos {

    private GoalDtos() {
    }

    public record GoalView(UUID id, String name, BigDecimal saved, BigDecimal target, int percent,
                           LocalDate targetDate, BigDecimal autoSaveAmount, Integer autoSaveWeekday,
                           String institutionName) {
    }

    public record GoalsOverview(BigDecimal totalSaved, List<GoalView> goals) {
    }

    /** The goal is opened at the same institution as fundingAccountId. */
    public record CreateGoal(@NotNull UUID fundingAccountId, @NotBlank @Size(max = 60) String name,
                             @NotNull BigDecimal targetAmount, LocalDate targetDate,
                             BigDecimal autoSaveAmount, @Min(1) @Max(7) Integer autoSaveWeekday) {
    }

    public record MoveMoney(@NotNull UUID accountId, @NotNull BigDecimal amount,
                            @NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    public record MoveReceipt(String reference, BigDecimal amount, BigDecimal goalBalance, BigDecimal accountBalance,
                              Instant createdAt) {
    }
}

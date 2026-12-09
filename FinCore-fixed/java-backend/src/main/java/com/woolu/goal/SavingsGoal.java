package com.woolu.goal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Settings for a GOAL account. The money itself sits in the account, with ledger lines like any other. */
@Entity
@Table(name = "savings_goals")
@Getter
@Setter
@NoArgsConstructor
public class SavingsGoal {

    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "target_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal targetAmount;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "auto_save_amount", precision = 19, scale = 2)
    private BigDecimal autoSaveAmount;

    /** 1 = Monday ... 7 = Sunday. */
    @Column(name = "auto_save_weekday")
    private Integer autoSaveWeekday;

    public SavingsGoal(UUID accountId, BigDecimal targetAmount, LocalDate targetDate) {
        this.accountId = accountId;
        this.targetAmount = targetAmount;
        this.targetDate = targetDate;
    }
}

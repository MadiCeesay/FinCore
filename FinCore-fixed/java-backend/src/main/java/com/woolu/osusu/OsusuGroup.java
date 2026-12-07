package com.woolu.osusu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "osusu_groups")
@Getter
@Setter
@NoArgsConstructor
public class OsusuGroup {

    @Id
    @Column(name = "institution_id")
    private UUID institutionId;

    @Column(name = "contribution_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal contributionAmount;

    @Column(name = "frequency_days", nullable = false)
    private int frequencyDays = 7;

    public OsusuGroup(UUID institutionId, BigDecimal contributionAmount, int frequencyDays) {
        this.institutionId = institutionId;
        this.contributionAmount = contributionAmount;
        this.frequencyDays = frequencyDays;
    }
}

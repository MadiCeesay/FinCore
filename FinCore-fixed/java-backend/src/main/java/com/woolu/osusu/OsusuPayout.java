package com.woolu.osusu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "osusu_payouts")
@Getter
@Setter
@NoArgsConstructor
public class OsusuPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(nullable = false)
    private int seq;

    @Column(name = "payout_date", nullable = false)
    private LocalDate payoutDate;

    @Column(name = "paid_out", nullable = false)
    private boolean paidOut = false;

    public OsusuPayout(UUID institutionId, UUID memberId, int seq, LocalDate payoutDate, boolean paidOut) {
        this.institutionId = institutionId;
        this.memberId = memberId;
        this.seq = seq;
        this.payoutDate = payoutDate;
        this.paidOut = paidOut;
    }
}

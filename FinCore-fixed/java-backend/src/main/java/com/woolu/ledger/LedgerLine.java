package com.woolu.ledger;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ledger_lines")
@Getter
@NoArgsConstructor
public class LedgerLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entry_id")
    private JournalEntry entry;

    /** The member account this line belongs to, or null for an internal (GL-only) line. */
    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "gl_code", nullable = false, length = 60)
    private String glCode;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal debit = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal credit = BigDecimal.ZERO;

    LedgerLine(JournalEntry entry, UUID accountId, String glCode, BigDecimal debit, BigDecimal credit) {
        this.entry = entry;
        this.accountId = accountId;
        this.glCode = glCode;
        this.debit = debit;
        this.credit = credit;
    }
}

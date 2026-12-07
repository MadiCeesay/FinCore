package com.woolu.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {

    /** Credits minus debits for an account: equals the balance of a savings or osusu account. */
    @Query("select coalesce(sum(l.credit), 0) - coalesce(sum(l.debit), 0) from LedgerLine l where l.accountId = :accountId")
    BigDecimal netCreditForAccount(@Param("accountId") UUID accountId);

    @Query("select coalesce(sum(l.debit), 0) - coalesce(sum(l.credit), 0) from LedgerLine l")
    BigDecimal totalImbalance();
}

package com.woolu.ledger;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Writes balanced journal entries. Callers change account balances themselves, under a row lock,
 * in the same transaction, so balances and ledger can never disagree.
 */
@Service
public class LedgerService {

    private final JournalEntryRepository entries;

    public LedgerService(JournalEntryRepository entries) {
        this.entries = entries;
    }

    public Builder entry(String reference, String type, String description) {
        return new Builder(reference, type, description);
    }

    public final class Builder {
        private final JournalEntry entry;
        private final List<LedgerLine> lines = new ArrayList<>();

        private Builder(String reference, String type, String description) {
            this.entry = new JournalEntry(reference, type, description);
        }

        public Builder debit(UUID accountId, String glCode, BigDecimal amount) {
            lines.add(new LedgerLine(entry, accountId, glCode, amount, BigDecimal.ZERO));
            return this;
        }

        public Builder credit(UUID accountId, String glCode, BigDecimal amount) {
            lines.add(new LedgerLine(entry, accountId, glCode, BigDecimal.ZERO, amount));
            return this;
        }

        /** Must be called inside the caller's transaction. */
        public JournalEntry post() {
            BigDecimal debits = BigDecimal.ZERO;
            BigDecimal credits = BigDecimal.ZERO;
            for (LedgerLine line : lines) {
                if (line.getDebit().signum() < 0 || line.getCredit().signum() < 0) {
                    throw new IllegalStateException("Negative ledger amount");
                }
                debits = debits.add(line.getDebit());
                credits = credits.add(line.getCredit());
            }
            if (lines.size() < 2 || debits.signum() == 0 || debits.compareTo(credits) != 0) {
                throw new IllegalStateException("Unbalanced journal entry " + entry.getReference());
            }
            lines.forEach(entry::addLine);
            return entries.save(entry);
        }
    }
}

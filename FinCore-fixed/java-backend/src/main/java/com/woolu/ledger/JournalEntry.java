package com.woolu.ledger;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One balanced money movement. Never updated or deleted: corrections are new, reversing entries. */
@Entity
@Table(name = "journal_entries")
@Getter
@NoArgsConstructor
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.PERSIST)
    private List<LedgerLine> lines = new ArrayList<>();

    public JournalEntry(String reference, String type, String description) {
        this.reference = reference;
        this.type = type;
        this.description = description;
    }

    void addLine(LedgerLine line) {
        lines.add(line);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}

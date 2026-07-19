package com.fincore.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ADT 1: BaseEntity
 *
 * Generic base class for all domain entities.
 * Demonstrates:
 *   - Strong encapsulation (protected fields)
 *   - Inheritance foundation (@MappedSuperclass)
 *   - Generics: typed ID parameter <ID>
 *   - Lifecycle callbacks for audit timestamps
 *
 * Assignment requirement: "A minimum of three ADTs designed for the application"
 */
@MappedSuperclass
@Getter
@Setter
public abstract class BaseEntity<ID> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected ID id;

    @Column(name = "created_at", updatable = false)
    protected LocalDateTime createdAt;

    @Column(name = "updated_at")
    protected LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

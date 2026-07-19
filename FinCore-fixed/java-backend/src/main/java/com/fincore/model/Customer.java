package com.fincore.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * ADT 3: Customer
 *
 * Represents a bank customer.
 * Demonstrates:
 *   - Inheritance from BaseEntity<Long>
 *   - One-to-many relationship with Account
 *   - Encapsulation (unmodifiable account list access)
 *   - @Builder, @NoArgsConstructor, @AllArgsConstructor (reusable components)
 */
@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer extends BaseEntity<Long> {

    @NotBlank(message = "First name is required")
    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Email(message = "Invalid email format")
    @Column(unique = true, nullable = false)
    private String email;

    @Pattern(regexp = "\\+?[0-9]{7,15}", message = "Invalid phone number")
    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "national_id", unique = true, length = 30)
    private String nationalId;

    @Column(name = "country", length = 60)
    private String country;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Account> accounts = new ArrayList<>();

    // Encapsulated read access
    public List<Account> getAccounts() {
        return java.util.Collections.unmodifiableList(accounts);
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }
}

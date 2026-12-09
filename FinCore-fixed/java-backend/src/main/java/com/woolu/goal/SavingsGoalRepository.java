package com.woolu.goal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, UUID> {
}

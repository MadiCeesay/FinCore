package com.woolu.bank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BankLinkRepository extends JpaRepository<BankLink, UUID> {

    List<BankLink> findByMemberIdAndStatusNotOrderByCreatedAt(UUID memberId, BankLink.Status status);
}

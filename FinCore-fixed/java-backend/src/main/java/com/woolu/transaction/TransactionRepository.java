package com.woolu.transaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionRecord, UUID> {

    Page<TransactionRecord> findByMemberIdOrderByCreatedAtDesc(UUID memberId, Pageable pageable);

    Page<TransactionRecord> findByMemberIdAndDirectionOrderByCreatedAtDesc(UUID memberId,
                                                                          TransactionRecord.Direction direction,
                                                                          Pageable pageable);
}

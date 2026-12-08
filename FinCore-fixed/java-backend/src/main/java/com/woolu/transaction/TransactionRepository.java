package com.woolu.transaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionRecord, UUID> {

    boolean existsByMemberId(UUID memberId);

    Page<TransactionRecord> findByMemberIdOrderByCreatedAtDesc(UUID memberId, Pageable pageable);

    Page<TransactionRecord> findByMemberIdAndDirectionOrderByCreatedAtDesc(UUID memberId,
                                                                          TransactionRecord.Direction direction,
                                                                          Pageable pageable);

    List<TransactionRecord> findByAccountIdInAndTypeAndCreatedAtAfter(Collection<UUID> accountIds,
                                                                      TransactionRecord.Type type,
                                                                      Instant after);

    List<TransactionRecord> findByMemberIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID memberId,
                                                                                          Instant from,
                                                                                          Instant to);
}

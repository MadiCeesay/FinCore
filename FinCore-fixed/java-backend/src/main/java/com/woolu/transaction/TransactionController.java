package com.woolu.transaction;

import com.woolu.auth.CurrentMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Tag(name = "Activity")
@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionRepository transactions;

    public TransactionController(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public record TransactionView(UUID id, UUID accountId, String direction, String type, BigDecimal amount,
                                  BigDecimal fee, BigDecimal balanceAfter, String counterparty, String description,
                                  String reference, String status, Instant createdAt) {
        static TransactionView of(TransactionRecord t) {
            return new TransactionView(t.getId(), t.getAccountId(), t.getDirection().name(), t.getType().name(),
                    t.getAmount(), t.getFee(), t.getBalanceAfter(), t.getCounterparty(), t.getDescription(),
                    t.getReference(), t.getStatus().name(), t.getCreatedAt());
        }
    }

    public record PageView<T>(List<T> items, int page, int size, long totalItems, boolean hasMore) {
    }

    @Operation(summary = "Activity feed, newest first; direction = IN or OUT to filter")
    @GetMapping
    @Transactional(readOnly = true)
    public PageView<TransactionView> list(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(required = false) TransactionRecord.Direction direction,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        UUID memberId = CurrentMember.id(jwt);
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<TransactionRecord> result = direction == null
                ? transactions.findByMemberIdOrderByCreatedAtDesc(memberId, request)
                : transactions.findByMemberIdAndDirectionOrderByCreatedAtDesc(memberId, direction, request);
        return new PageView<>(result.map(TransactionView::of).getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.hasNext());
    }
}

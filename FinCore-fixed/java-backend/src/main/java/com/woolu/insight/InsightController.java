package com.woolu.insight;

import com.woolu.auth.CurrentMember;
import com.woolu.common.ApiException;
import com.woolu.transaction.TransactionRecord;
import com.woolu.transaction.TransactionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Monthly money in and out, and where the money went. Moves between the member's own accounts are left out. */
@Tag(name = "Insights")
@RestController
@RequestMapping("/api/v1/insights")
public class InsightController {

    private static final ZoneId BANJUL = ZoneId.of("Africa/Banjul");
    private static final Set<TransactionRecord.Type> INTERNAL =
            EnumSet.of(TransactionRecord.Type.GOAL_SAVE, TransactionRecord.Type.GOAL_WITHDRAW);

    private final TransactionRepository transactions;

    public InsightController(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public record Category(String key, String label, BigDecimal amount) {
    }

    public record MonthInsights(String month, BigDecimal moneyIn, BigDecimal moneyOut, List<Category> spending) {
    }

    @Operation(summary = "Insights for a month, e.g. month=2026-11 (defaults to this month)")
    @GetMapping
    @Transactional(readOnly = true)
    public MonthInsights month(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String month) {
        YearMonth ym;
        try {
            ym = month == null ? YearMonth.now(BANJUL) : YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("INVALID_MONTH", "Use the format YYYY-MM");
        }
        UUID memberId = CurrentMember.id(jwt);
        Instant from = ym.atDay(1).atStartOfDay(BANJUL).toInstant();
        Instant to = ym.plusMonths(1).atDay(1).atStartOfDay(BANJUL).toInstant();

        BigDecimal in = BigDecimal.ZERO;
        BigDecimal out = BigDecimal.ZERO;
        Map<String, Category> spending = new LinkedHashMap<>();
        for (TransactionRecord t : transactions.findByMemberIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(memberId, from, to)) {
            if (INTERNAL.contains(t.getType()) || t.getStatus() != TransactionRecord.Status.COMPLETED) {
                continue;
            }
            if (t.getDirection() == TransactionRecord.Direction.IN) {
                if (t.getType() == TransactionRecord.Type.CONTRIBUTION) {
                    add(spending, "OSUSU", "Osusu", t.getAmount());
                    out = out.add(t.getAmount());
                } else {
                    in = in.add(t.getAmount());
                }
                continue;
            }
            out = out.add(t.getAmount());
            switch (t.getType()) {
                case TRANSFER_OUT -> add(spending, "SENT", "Sent to people", t.getAmount());
                case MERCHANT_PAYMENT -> add(spending, "SHOPS", "Shops", t.getAmount());
                case LOAN_REPAYMENT -> add(spending, "LOANS", "Loan repayment", t.getAmount());
                case BILL_PAYMENT -> {
                    boolean airtime = t.getCounterparty() != null && t.getCounterparty().toLowerCase().contains("airtime");
                    if (airtime) {
                        add(spending, "AIRTIME", "Airtime", t.getAmount());
                    } else {
                        add(spending, "BILLS", "Bills and fees", t.getAmount());
                    }
                }
                default -> add(spending, "OTHER", "Other", t.getAmount());
            }
        }
        List<Category> sorted = new ArrayList<>(spending.values());
        sorted.sort(Comparator.comparing(Category::amount).reversed());
        return new MonthInsights(ym.toString(), in, out, sorted);
    }

    private static void add(Map<String, Category> map, String key, String label, BigDecimal amount) {
        Category current = map.get(key);
        map.put(key, new Category(key, label, current == null ? amount : current.amount().add(amount)));
    }
}

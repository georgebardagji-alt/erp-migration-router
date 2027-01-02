package com.bardaghji.erpmigration.reconciliation.readiness;

import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Answers one question: is there enough proof that S/4 gives the same answers as ECC for this warehouse? */
@Service
public class ReadinessService {

    private final ReportRepository reports;
    private final CutoverCriteria criteria;

    public ReadinessService(ReportRepository reports, CutoverCriteria criteria) {
        this.reports = reports;
        this.criteria = criteria;
    }

    public WarehouseReadiness readiness(String warehouse, Instant since) {
        Map<ReconciliationStatus, Long> results = reports.countByStatus(warehouse, since);
        long orders = reports.countComparedOrders(warehouse, since);
        BigDecimal matchRate = matchRate(results);

        List<String> reasons = new ArrayList<>();
        if (orders < criteria.minOrders()) {
            reasons.add("%d different orders compared, at least %d needed".formatted(orders, criteria.minOrders()));
        }
        if (matchRate != null && matchRate.compareTo(criteria.minMatchRatePct()) < 0) {
            reasons.add("Match rate is %s %%, at least %s %% needed"
                    .formatted(matchRate.toPlainString(), criteria.minMatchRatePct().toPlainString()));
        }
        return new WarehouseReadiness(warehouse, since, reasons.isEmpty() ? Verdict.READY : Verdict.NOT_READY,
                reasons, orders, matchRate, results, reports.topDiscrepancies(warehouse, since));
    }

    /** Rounded down: 99.496 % must not become 99.50 % and pass a limit of 99.5 %. */
    private static BigDecimal matchRate(Map<ReconciliationStatus, Long> results) {
        long matches = results.get(ReconciliationStatus.MATCH);
        long compared = results.values().stream().mapToLong(Long::longValue).sum()
                - results.get(ReconciliationStatus.PRIMARY_ERROR);
        return compared == 0 ? null : BigDecimal.valueOf(matches * 100)
                .divide(BigDecimal.valueOf(compared), 2, RoundingMode.DOWN);
    }
}

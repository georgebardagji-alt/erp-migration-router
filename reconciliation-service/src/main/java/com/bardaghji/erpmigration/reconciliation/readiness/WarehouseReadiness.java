package com.bardaghji.erpmigration.reconciliation.readiness;

import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * @param reasons      why the warehouse is not ready; empty when it is
 * @param matchRatePct null if nothing was compared
 */
public record WarehouseReadiness(String warehouse, Instant since, Verdict verdict, List<String> reasons,
                                 long distinctOrders, BigDecimal matchRatePct,
                                 Map<ReconciliationStatus, Long> results, List<FieldCount> topDiscrepancies) {
}

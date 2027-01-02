package com.bardaghji.erpmigration.reconciliation.readiness;

import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;
import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;

import java.time.Instant;
import java.util.List;

/** One reconciled request, as shown to the migration team. correlationId also finds it in the nginx and adapter logs. */
public record ResultDetail(String correlationId, String orderId, ReconciliationStatus status, String error,
                           Instant recordedAt, List<FieldDiff> discrepancies) {
}

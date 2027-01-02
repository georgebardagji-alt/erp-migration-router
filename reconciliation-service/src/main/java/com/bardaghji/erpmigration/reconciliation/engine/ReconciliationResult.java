package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;

import java.util.List;

/** The conclusion for one request. errorSummary is null unless one of the calls failed. */
public record ReconciliationResult(CallPair pair, ReconciliationStatus status, List<FieldDiff> diffs,
                                   String errorSummary) {

    static ReconciliationResult of(CallPair pair, ReconciliationStatus status) {
        return new ReconciliationResult(pair, status, List.of(), null);
    }

    static ReconciliationResult failed(CallPair pair, ReconciliationStatus status, ErpCallView failedCall) {
        return new ReconciliationResult(pair, status, List.of(), failedCall.error());
    }

    static ReconciliationResult mismatch(CallPair pair, List<FieldDiff> diffs) {
        return new ReconciliationResult(pair, ReconciliationStatus.MISMATCH, diffs, null);
    }
}

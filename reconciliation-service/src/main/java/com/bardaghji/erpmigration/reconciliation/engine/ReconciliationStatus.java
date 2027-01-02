package com.bardaghji.erpmigration.reconciliation.engine;

public enum ReconciliationStatus {
    MATCH,
    MISMATCH,
    /** S/4 or its mapping failed: a migration defect, counted against S/4. */
    SHADOW_ERROR,
    /** No shadow row after the grace period. Counted against S/4: no proof means not ready. */
    MISSING_SHADOW,
    /** ECC failed, so there is nothing to compare. Not counted. */
    PRIMARY_ERROR
}

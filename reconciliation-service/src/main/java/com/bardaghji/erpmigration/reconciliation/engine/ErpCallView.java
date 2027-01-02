package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.contract.CallOutcome;

/** The part of an integration.erp_call row that reconciliation needs. That table belongs to order-adapter. */
public record ErpCallView(long id, CallOutcome outcome, String canonicalPayload, String payloadHash,
                          String errorMessage) {

    boolean succeeded() {
        return outcome == CallOutcome.SUCCESS;
    }

    String error() {
        return outcome + ": " + errorMessage;
    }
}

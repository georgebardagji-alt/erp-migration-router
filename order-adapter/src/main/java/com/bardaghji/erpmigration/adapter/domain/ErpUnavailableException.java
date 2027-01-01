package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public class ErpUnavailableException extends IntegrationException {

    /** @param cause the I/O error, or null when the ERP did answer, but with an error status */
    public ErpUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public CallOutcome outcome() {
        return CallOutcome.ERP_UNAVAILABLE;
    }
}

package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public abstract class IntegrationException extends RuntimeException{
    protected IntegrationException(String message, Throwable cause) {
        super(message, cause);
    }

    public abstract CallOutcome outcome();

    public String rawPayload() {
        return null;
    }
}

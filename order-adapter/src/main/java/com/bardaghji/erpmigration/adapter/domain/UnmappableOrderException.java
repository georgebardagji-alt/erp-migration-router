package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public class UnmappableOrderException extends IntegrationException{
    private final String rawPayload;

    private UnmappableOrderException(String message, Throwable cause, String rawPayload) {
        super(message, cause);
        this.rawPayload = rawPayload;
    }

    public static UnmappableOrderException forField(String field, String rawValue, Throwable cause) {
        String message = "Failed to map field '" + field + "' with value '" + rawValue + "'";
        return new UnmappableOrderException(message, cause, null);
    }

    public UnmappableOrderException withRawPayload(String rawPayload) {
        return new UnmappableOrderException(getMessage(), this, rawPayload);
    }
    @Override
    public CallOutcome outcome() {
        return CallOutcome.UNMAPPABLE;
    }

    @Override
    public String rawPayload() {
        return rawPayload;
    }
}

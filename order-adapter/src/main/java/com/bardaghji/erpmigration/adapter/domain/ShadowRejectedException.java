package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public class ShadowRejectedException extends IntegrationException{

    public ShadowRejectedException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public CallOutcome outcome() {
        return CallOutcome.REJECTED;
    }
}

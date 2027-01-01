package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

import java.util.Objects;

public class ErpUnavailableException extends IntegrationException{
    public ErpUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public CallOutcome outcome() {
        return CallOutcome.ERP_UNAVAILABLE;
    }
}

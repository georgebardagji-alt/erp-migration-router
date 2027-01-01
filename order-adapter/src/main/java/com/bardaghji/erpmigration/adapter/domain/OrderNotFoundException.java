package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public class OrderNotFoundException extends IntegrationException {

    public OrderNotFoundException(String orderId) {
        super("Order not found: " + orderId, null);
    }

    @Override
    public CallOutcome outcome() {
        return CallOutcome.NOT_FOUND;
    }
}

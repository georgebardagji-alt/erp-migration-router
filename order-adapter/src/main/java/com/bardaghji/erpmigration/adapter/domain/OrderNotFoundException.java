package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;

public class OrderNotFoundException extends IntegrationException{
    private final String orderId;

    public OrderNotFoundException(String orderId, Throwable cause) {
        super("Order not found: " + orderId, cause);
        this.orderId = orderId;
    }
    public String getOrderId(){
        return orderId;
    }

    @Override
    public CallOutcome outcome(){
        return CallOutcome.NOT_FOUND;
    }

}

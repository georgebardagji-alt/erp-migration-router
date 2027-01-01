package com.bardaghji.erpmigration.adapter.erp.s4;

import com.fasterxml.jackson.annotation.JsonProperty;

public record S4SalesOrderItem(@JsonProperty("SalesOrderItem") String salesOrderItem,
                               @JsonProperty("Material") String material,
                               @JsonProperty("RequestedQuantity") String requestedQuantity,
                               @JsonProperty("RequestedQuantityUnit") String requestedQuantityUnit) {}

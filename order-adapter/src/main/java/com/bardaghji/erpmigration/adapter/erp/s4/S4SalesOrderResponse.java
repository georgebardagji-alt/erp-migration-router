package com.bardaghji.erpmigration.adapter.erp.s4;

import com.fasterxml.jackson.annotation.JsonProperty;

/** OData v2 envelope: the order is wrapped in "d". */
public record S4SalesOrderResponse(@JsonProperty("d") S4SalesOrder d) {}

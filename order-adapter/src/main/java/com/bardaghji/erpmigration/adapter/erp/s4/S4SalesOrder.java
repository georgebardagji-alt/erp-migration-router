package com.bardaghji.erpmigration.adapter.erp.s4;

import com.fasterxml.jackson.annotation.JsonProperty;

/** S/4 payload as sent by the OData service: everything is text, typing happens in S4OrderMapper. */
public record S4SalesOrder(@JsonProperty("SalesOrder") String salesOrder,
                           @JsonProperty("SoldToParty") String soldToParty,
                           @JsonProperty("SalesOrderDate") String salesOrderDate,
                           @JsonProperty("TotalNetAmount") String totalNetAmount,
                           @JsonProperty("TransactionCurrency") String transactionCurrency,
                           @JsonProperty("OverallSDProcessStatus") String overallSDProcessStatus,
                           @JsonProperty("to_Item") S4ItemCollection toItem) {}

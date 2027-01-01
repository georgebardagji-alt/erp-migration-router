package com.bardaghji.erpmigration.adapter.erp.s4;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Expanded navigation property. Without $expand, OData sends "__deferred" instead and results is null. */
public record S4ItemCollection(@JsonProperty("results") List<S4SalesOrderItem> results) {}

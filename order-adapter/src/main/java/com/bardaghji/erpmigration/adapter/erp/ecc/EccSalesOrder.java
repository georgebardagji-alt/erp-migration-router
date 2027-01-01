package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** ECC payload as sent by SAP: everything is text, typing happens in EccOrderMapper. */
public record EccSalesOrder(@JsonProperty("VBELN") String vbeln,
                            @JsonProperty("KUNNR") String kunnr,
                            @JsonProperty("AUDAT") String audat,
                            @JsonProperty("NETWR") String netwr,
                            @JsonProperty("WAERK") String waerk,
                            @JsonProperty("GBSTK") String gbstk,
                            @JsonProperty("ITEMS") List<EccSalesOrderItem> items) {}

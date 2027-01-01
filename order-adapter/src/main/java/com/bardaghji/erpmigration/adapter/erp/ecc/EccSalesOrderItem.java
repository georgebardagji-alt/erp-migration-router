package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.fasterxml.jackson.annotation.JsonProperty;

record EccSalesOrderItem(@JsonProperty("POSNR") String posnr,
                         @JsonProperty("MATNR") String matnr,
                         @JsonProperty("KWMENG") String kwmeng,
                         @JsonProperty("VRKME") String vrkme) {}

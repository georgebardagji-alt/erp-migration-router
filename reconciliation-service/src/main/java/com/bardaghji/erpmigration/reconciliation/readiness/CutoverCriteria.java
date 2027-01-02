package com.bardaghji.erpmigration.reconciliation.readiness;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.math.BigDecimal;

/**
 * What a warehouse must prove before it moves to S/4.
 *
 * @param minOrders       different orders compared. Requests would be a weaker proof: the WMS reads the same order often.
 * @param minMatchRatePct share of requests where S/4 gave the same answer as ECC
 */
@ConfigurationProperties("reconciliation.cutover-criteria")
public record CutoverCriteria(@DefaultValue("500") int minOrders, @DefaultValue("99.5") BigDecimal minMatchRatePct) {

    public CutoverCriteria {
        if (minOrders < 1) {
            throw new IllegalArgumentException("min-orders must be at least 1: a warehouse without proof is not ready");
        }
    }
}

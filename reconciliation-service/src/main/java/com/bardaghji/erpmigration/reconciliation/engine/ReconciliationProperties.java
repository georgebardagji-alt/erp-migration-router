package com.bardaghji.erpmigration.reconciliation.engine;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param gracePeriod time left to the shadow call to finish and to be recorded before concluding that it is missing
 * @param batchSize   how many requests are read at once
 */
@ConfigurationProperties("reconciliation")
public record ReconciliationProperties(@DefaultValue("30s") Duration gracePeriod, @DefaultValue("200") int batchSize) {
}

package com.bardaghji.erpmigration.reconciliation.engine;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationScheduler.class);

    private final ReconciliationService service;

    ReconciliationScheduler(ReconciliationService service) {
        this.service = service;
    }

    /** Fixed delay, not fixed rate: the next run starts after the end of the previous one, they never overlap. */
    @Scheduled(initialDelayString = "${reconciliation.batch-delay}", fixedDelayString = "${reconciliation.batch-delay}")
    void run() {
        int saved = service.reconcilePending();
        if (saved > 0) {
            log.info("Reconciled {} requests", saved);
        }
    }
}

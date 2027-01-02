package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;
import com.bardaghji.erpmigration.reconciliation.comparison.OrderComparator;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/** Turns the calls recorded by the adapters into one conclusion per request. */
@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final PendingCallReader reader;
    private final OrderComparator comparator;
    private final CanonicalSerializer serializer;
    private final ResultRepository repository;
    private final ReconciliationProperties properties;
    private final MeterRegistry meters;

    public ReconciliationService(PendingCallReader reader, OrderComparator comparator, CanonicalSerializer serializer,
                                 ResultRepository repository, ReconciliationProperties properties, MeterRegistry meters) {
        this.reader = reader;
        this.comparator = comparator;
        this.serializer = serializer;
        this.repository = repository;
        this.properties = properties;
        this.meters = meters;
    }

    /** Reconciles everything that is pending, batch by batch. Returns the number of results saved. */
    public int reconcilePending() {
        int total = 0;
        int saved;
        do {
            saved = reconcileBatch();
            total += saved;
        } while (saved == properties.batchSize());
        return total;
    }

    private int reconcileBatch() {
        int saved = 0;
        for (CallPair pair : reader.findPending(properties.gracePeriod(), properties.batchSize())) {
            if (reconcileAndSave(pair)) {
                saved++;
            }
        }
        return saved;
    }

    /** One bad row must not stop the others. If the database is down, the batch stops and the next run resumes. */
    private boolean reconcileAndSave(CallPair pair) {
        ReconciliationResult result;
        try {
            result = reconcile(pair);
        } catch (RuntimeException ex) {
            log.error("Payloads cannot be compared, correlationId={}", pair.correlationId(), ex);
            return false;
        }
        try {
            repository.save(result);
        } catch (DuplicateKeyException ex) {
            log.info("Already reconciled by another run, correlationId={}", pair.correlationId());
            return false;
        } catch (DataIntegrityViolationException ex) {
            log.error("Result refused by the database, correlationId={}", pair.correlationId(), ex);
            return false;
        }
        meters.counter("reconciliation.results",
                "warehouse", pair.warehouseCode(), "status", result.status().name()).increment();
        return true;
    }

    ReconciliationResult reconcile(CallPair pair) {
        ErpCallView ecc = pair.primary();
        ErpCallView s4 = pair.shadow();
        if (!ecc.succeeded()) {
            return ReconciliationResult.failed(pair, ReconciliationStatus.PRIMARY_ERROR, ecc);
        }
        if (s4 == null) {
            return ReconciliationResult.of(pair, ReconciliationStatus.MISSING_SHADOW);
        }
        if (!s4.succeeded()) {
            return ReconciliationResult.failed(pair, ReconciliationStatus.SHADOW_ERROR, s4);
        }
        // Equal hashes prove that the orders are identical, without reading the JSON
        if (ecc.payloadHash().equals(s4.payloadHash())) {
            return ReconciliationResult.of(pair, ReconciliationStatus.MATCH);
        }
        List<FieldDiff> diffs = comparator.compare(
                serializer.fromJson(ecc.canonicalPayload()), serializer.fromJson(s4.canonicalPayload()));
        // Different hashes without a business difference: possible while the two adapters run different versions
        return diffs.isEmpty()
                ? ReconciliationResult.of(pair, ReconciliationStatus.MATCH)
                : ReconciliationResult.mismatch(pair, diffs);
    }
}

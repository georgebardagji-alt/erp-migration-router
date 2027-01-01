package com.bardaghji.erpmigration.adapter.persistence;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.IntegrationException;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.contract.ErpSystem;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

/**
 * Writes one row per ERP call, in the background and best effort. Whatever happens here, the caller gets
 * neither an exception nor a delay: a lost row is logged and counted, a lost order would stop a warehouse.
 */
@Component
public class ErpCallRecorder {

    private static final Logger log = LoggerFactory.getLogger(ErpCallRecorder.class);

    private final ErpCallRepository repository;
    private final CanonicalSerializer serializer;
    private final Executor executor;
    private final Counter failures;

    public ErpCallRecorder(ErpCallRepository repository, CanonicalSerializer serializer,
                           @Qualifier("erpCallExecutor") Executor executor, MeterRegistry meters) {
        this.repository = repository;
        this.serializer = serializer;
        this.executor = executor;
        this.failures = Counter.builder("erp.call.record.failures")
                .description("ERP calls that could not be recorded in erp_call")
                .register(meters);
    }

    public void recordSuccess(RequestContext context, ErpSystem erpSystem, ErpFetchResult result, long latencyMs) {
        Instant calledAt = Instant.now();   // the time of the call, not of the insert
        submit(context, () -> {
            String json = serializer.toJson(result.order());
            return ErpCall.success(context, erpSystem, json, serializer.sha256Hex(json), result.rawPayload(), latencyMs, calledAt);
        });
    }

    public void recordFailure(RequestContext context, ErpSystem erpSystem, IntegrationException ex, long latencyMs) {
        Instant calledAt = Instant.now();
        submit(context, () -> ErpCall.failure(context, erpSystem, ex, latencyMs, calledAt));
    }

    private void submit(RequestContext context, Supplier<ErpCall> call) {
        try {
            executor.execute(() -> save(context, call));
        } catch (RejectedExecutionException ex) {   // the queue is full: the database has been slow or down for a while
            countFailure(context, ex);
        }
    }

    private void save(RequestContext context, Supplier<ErpCall> call) {
        try {
            repository.save(call.get());
        } catch (DataIntegrityViolationException ex) {
            if (isDuplicate(ex)) {
                // nginx retried the request: the first row is enough
                log.info("ERP call already recorded, correlationId={}", context.correlationId());
            } else {
                countFailure(context, ex);
            }
        } catch (RuntimeException ex) {
            countFailure(context, ex);
        }
    }

    private static boolean isDuplicate(DataIntegrityViolationException ex) {
        return ex.getCause() instanceof ConstraintViolationException violation
                && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE;
    }

    private void countFailure(RequestContext context, RuntimeException ex) {
        failures.increment();
        log.error("ERP call not recorded, correlationId={}", context.correlationId(), ex);
    }
}

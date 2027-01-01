package com.bardaghji.erpmigration.adapter.application;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.IntegrationException;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.persistence.ErpCallRecorder;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import org.springframework.stereotype.Service;

import java.time.Duration;

/** Calls the ERP and records the result. Does not know which ERP it talks to. Circuit breakers are added in P7. */
@Service
public class OrderIntegrationService {

    private final ErpSourceAdapter adapter;
    private final ErpCallRecorder recorder;

    public OrderIntegrationService(ErpSourceAdapter adapter, ErpCallRecorder recorder) {
        this.adapter = adapter;
        this.recorder = recorder;
    }

    public CanonicalOrder handle(RequestContext context) {
        long start = System.nanoTime();
        try {
            ErpFetchResult result = adapter.fetch(context.orderId());
            recorder.recordSuccess(context, adapter.system(), result, elapsedMs(start));
            return result.order();
        } catch (IntegrationException ex) {
            recorder.recordFailure(context, adapter.system(), ex, elapsedMs(start));
            throw ex;
        }
    }

    private static long elapsedMs(long start) {
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }
}

package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.contract.CallOutcome;
import com.bardaghji.erpmigration.reconciliation.comparison.OrderComparator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The cases that real calls rarely produce. The others are in ReconciliationTests. */
class ReconciliationServiceTest {

    private static final String JSON = """
            {"orderId": "1", "customerId": "2", "orderDate": "2026-09-20", "totalAmount": "%s", "currency": "EUR",
             "status": "OPEN", "items": [{"lineNumber": 10, "sku": "A", "quantity": "1", "unit": "EA"}]}""";

    private final PendingCallReader reader = mock(PendingCallReader.class);
    private final ResultRepository repository = mock(ResultRepository.class);
    private final ReconciliationService service = new ReconciliationService(reader, new OrderComparator(),
            new CanonicalSerializer(), repository, new ReconciliationProperties(Duration.ofSeconds(30), 200),
            new SimpleMeterRegistry());

    @Test
    void differentHashesWithoutBusinessDifference_isAMatch() {
        CallPair pair = pair("a", call(JSON.formatted("50.00"), "hash-1"), call(JSON.formatted("50"), "hash-2"));

        assertThat(service.reconcile(pair).status()).isEqualTo(ReconciliationStatus.MATCH);
    }

    @Test
    void anUnreadablePayloadDoesNotStopTheOthers() {
        CallPair unreadable = pair("a", call("{}", "hash-1"), call("{}", "hash-2"));
        CallPair good = pair("b", call(JSON, "same"), call(JSON, "same"));
        when(reader.findPending(any(), anyInt())).thenReturn(List.of(unreadable, good));

        assertThat(service.reconcilePending()).isEqualTo(1);
        verify(repository).save(ReconciliationResult.of(good, ReconciliationStatus.MATCH));
    }

    @Test
    void aRequestReconciledByAnotherRunIsSkipped() {
        CallPair first = pair("a", call(JSON, "same"), call(JSON, "same"));
        CallPair second = pair("b", call(JSON, "same"), call(JSON, "same"));
        when(reader.findPending(any(), anyInt())).thenReturn(List.of(first, second));
        doThrow(new DuplicateKeyException("already there")).when(repository)
                .save(ReconciliationResult.of(first, ReconciliationStatus.MATCH));

        assertThat(service.reconcilePending()).isEqualTo(1);
    }

    private static CallPair pair(String correlationId, ErpCallView ecc, ErpCallView s4) {
        return new CallPair(correlationId, "BE01", "1", Instant.EPOCH, ecc, s4);
    }

    private static ErpCallView call(String json, String hash) {
        return new ErpCallView(1, CallOutcome.SUCCESS, json, hash, null);
    }
}

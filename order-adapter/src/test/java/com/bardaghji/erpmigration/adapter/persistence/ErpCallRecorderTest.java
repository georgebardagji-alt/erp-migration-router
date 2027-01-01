package com.bardaghji.erpmigration.adapter.persistence;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The promise of the recorder: no exception ever reaches the caller, but every lost row is counted. */
class ErpCallRecorderTest {

    private static final RequestContext CONTEXT = new RequestContext("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01",
            "BE01", "4500123", MigrationPhase.SHADOW, CallMode.PRIMARY, "wms-client");

    private final ErpCallRepository repository = mock(ErpCallRepository.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

    @Test
    void databaseDown_isCountedButNotThrown() {
        when(repository.save(any())).thenThrow(new CannotCreateTransactionException("no connection"));

        assertThatCode(() -> record(Runnable::run)).doesNotThrowAnyException();   // Runnable::run = same thread

        assertThat(failures()).isEqualTo(1);
    }

    @Test
    void fullQueue_isCountedButNotThrown() {
        Executor fullQueue = task -> {
            throw new RejectedExecutionException("queue full");
        };

        assertThatCode(() -> record(fullQueue)).doesNotThrowAnyException();

        assertThat(failures()).isEqualTo(1);
    }

    @Test
    void recordedCall_isNotCountedAsAFailure() {
        record(Runnable::run);

        assertThat(failures()).isZero();
    }

    private void record(Executor executor) {
        new ErpCallRecorder(repository, new CanonicalSerializer(), executor, meters)
                .recordFailure(CONTEXT, ErpSystem.ECC, new ErpUnavailableException("ECC call failed", null), 12);
    }

    private double failures() {
        return meters.get("erp.call.record.failures").counter().count();
    }
}

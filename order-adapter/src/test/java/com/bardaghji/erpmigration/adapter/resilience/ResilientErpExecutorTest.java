package com.bardaghji.erpmigration.adapter.resilience;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import com.bardaghji.erpmigration.adapter.domain.ShadowRejectedException;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses the production settings: the breaker opens after 20 calls, the bulkhead accepts 10. */
class ResilientErpExecutorTest {

    private final ResilientErpExecutor executor = new ResilientErpExecutor(
            CircuitBreakerRegistry.of(ResilienceConfiguration.circuitBreakerConfig()),
            BulkheadRegistry.of(ResilienceConfiguration.bulkheadConfig()));

    private final AtomicInteger erpCalls = new AtomicInteger();

    private final Supplier<String> erpDown = () -> {
        erpCalls.incrementAndGet();
        throw new ErpUnavailableException("ERP down", null);
    };

    private final Supplier<String> orderNotFound = () -> {
        erpCalls.incrementAndGet();
        throw new OrderNotFoundException("9900001");
    };

    @Test
    void opensAfter20Failures_andStopsCallingTheErp() {
        callTimes(20, ErpSystem.ECC, CallMode.PRIMARY, erpDown);

        assertThatThrownBy(() -> executor.execute(ErpSystem.ECC, CallMode.PRIMARY, erpDown))
                .isInstanceOf(ErpUnavailableException.class)
                .hasMessageContaining("ecc-primary is open");
        assertThat(erpCalls).hasValue(20);   // the 21st call never reached the ERP
    }

    @Test
    void ordersNotFound_neverOpenTheBreaker() {
        callTimes(100, ErpSystem.ECC, CallMode.PRIMARY, orderNotFound);

        assertThat(executor.execute(ErpSystem.ECC, CallMode.PRIMARY, () -> "order")).isEqualTo("order");
    }

    @Test
    void shadowFailures_doNotStopWarehousesLiveOnS4() {
        callTimes(20, ErpSystem.S4, CallMode.SHADOW, erpDown);

        // Without this check, the test would also pass if no breaker had opened at all
        assertThatThrownBy(() -> executor.execute(ErpSystem.S4, CallMode.SHADOW, () -> "order"))
                .isInstanceOf(ErpUnavailableException.class)
                .hasMessageContaining("s4-shadow is open");

        assertThat(executor.execute(ErpSystem.S4, CallMode.PRIMARY, () -> "order")).isEqualTo("order");
    }

    @Test
    void refusesThe11thShadowCallInProgress() {
        // Each call starts the next one before it ends, so they are all in progress together
        assertThatThrownBy(() -> nestedShadowCalls(11)).isInstanceOf(ShadowRejectedException.class);
        assertThat(nestedShadowCalls(10)).isEqualTo("order");
    }

    private String nestedShadowCalls(int count) {
        return executor.execute(ErpSystem.S4, CallMode.SHADOW,
                () -> count == 1 ? "order" : nestedShadowCalls(count - 1));
    }

    /** Calls the ERP several times and ignores the failures, as independent requests would. */
    private void callTimes(int times, ErpSystem erpSystem, CallMode mode, Supplier<String> call) {
        for (int i = 0; i < times; i++) {
            assertThatThrownBy(() -> executor.execute(erpSystem, mode, call)).isNotNull();
        }
    }
}

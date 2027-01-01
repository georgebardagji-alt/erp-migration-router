package com.bardaghji.erpmigration.adapter.resilience;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.ShadowRejectedException;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Protects every ERP call. There is one breaker per ERP and per call mode (ecc-primary, s4-primary, s4-shadow):
 * adapter-s4 serves real traffic and shadow traffic, and a failing experiment must not stop live warehouses.
 * This is the only class that knows Resilience4j: its exceptions are translated to ours.
 */
@Component
public class ResilientErpExecutor {

    private final CircuitBreakerRegistry breakers;
    private final BulkheadRegistry bulkheads;

    public ResilientErpExecutor(CircuitBreakerRegistry breakers, BulkheadRegistry bulkheads) {
        this.breakers = breakers;
        this.bulkheads = bulkheads;
    }

    public <T> T execute(ErpSystem erpSystem, CallMode mode, Supplier<T> call) {
        String name = (erpSystem + "-" + mode).toLowerCase(Locale.ROOT);
        CircuitBreaker breaker = breakers.circuitBreaker(name);
        try {
            if (mode == CallMode.SHADOW) {
                return bulkheads.bulkhead(name).executeSupplier(() -> breaker.executeSupplier(call));
            }
            return breaker.executeSupplier(call);
        } catch (CallNotPermittedException ex) {
            throw new ErpUnavailableException("Circuit breaker " + name + " is open", ex);
        } catch (BulkheadFullException ex) {
            throw new ShadowRejectedException("Too many shadow calls in progress", ex);
        }
    }
}

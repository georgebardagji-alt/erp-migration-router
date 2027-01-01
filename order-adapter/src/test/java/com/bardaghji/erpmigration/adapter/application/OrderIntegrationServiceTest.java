package com.bardaghji.erpmigration.adapter.application;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.persistence.ErpCallRecorder;
import com.bardaghji.erpmigration.adapter.resilience.ResilientErpExecutor;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class OrderIntegrationServiceTest {

    private static final RequestContext CONTEXT = new RequestContext("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01",
            "BE01", "4500123", MigrationPhase.SHADOW, CallMode.PRIMARY, "wms-client");

    private final ErpSourceAdapter adapter = mock(ErpSourceAdapter.class);
    private final ErpCallRecorder recorder = mock(ErpCallRecorder.class);
    private final ResilientErpExecutor executor =
            new ResilientErpExecutor(CircuitBreakerRegistry.ofDefaults(), BulkheadRegistry.ofDefaults());
    private final OrderIntegrationService service = new OrderIntegrationService(adapter, executor, recorder);

    @BeforeEach
    void setUp() {
        when(adapter.system()).thenReturn(ErpSystem.ECC);
    }

    @Test
    void returnsTheOrderAndRecordsTheSuccess() {
        CanonicalOrder order = new CanonicalOrder("4500123", "100123", LocalDate.of(2026, 9, 20), new BigDecimal("50"),
                "EUR", OrderStatus.OPEN, List.of(new CanonicalOrderItem(10, "MAT-001", new BigDecimal("2"), "EA")));
        ErpFetchResult result = new ErpFetchResult("{}", order);
        when(adapter.fetch("4500123")).thenReturn(result);

        assertThat(service.handle(CONTEXT)).isSameAs(order);

        verify(recorder).recordSuccess(eq(CONTEXT), eq(ErpSystem.ECC), eq(result), anyLong());
        verifyNoMoreInteractions(recorder);
    }

    @Test
    void recordsTheFailureAndRethrowsIt() {
        OrderNotFoundException failure = new OrderNotFoundException("4500123");
        when(adapter.fetch("4500123")).thenThrow(failure);

        assertThatThrownBy(() -> service.handle(CONTEXT)).isSameAs(failure);

        verify(recorder).recordFailure(eq(CONTEXT), eq(ErpSystem.ECC), eq(failure), anyLong());
        verifyNoMoreInteractions(recorder);
    }
}

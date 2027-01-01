package com.bardaghji.erpmigration.adapter;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.persistence.ErpCall;
import com.bardaghji.erpmigration.adapter.persistence.ErpCallRepository;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.CallOutcome;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** From the HTTP request to the erp_call row, on a real MySQL. Only the ERP is replaced. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ErpCallRecordingTests {

    private static final String CORRELATION_ID = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01";
    private static final String RAW_JSON = "{\"VBELN\": \"0004500123\"}";
    private static final CanonicalOrder ORDER = new CanonicalOrder("4500123", "100123", LocalDate.of(2026, 9, 20),
            new BigDecimal("50.00"), "EUR", OrderStatus.OPEN,
            List.of(new CanonicalOrderItem(10, "MAT-001", new BigDecimal("2.000"), "EA")));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ErpCallRepository repository;

    @Autowired
    private CanonicalSerializer serializer;

    @Autowired
    private ThreadPoolTaskExecutor erpCallExecutor;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private ErpSourceAdapter adapter;

    private long expectedTasks;

    @BeforeEach
    void setUp() {
        expectedTasks = completedTasks();
        repository.deleteAll();
        when(adapter.system()).thenReturn(ErpSystem.ECC);
    }

    @Test
    void success_isRecordedWithItsHashAndRawPayload() throws Exception {
        when(adapter.fetch("4500123")).thenReturn(new ErpFetchResult(RAW_JSON, ORDER));

        callAdapter(200);

        ErpCall call = onlyRow();
        assertThat(call.getCorrelationId()).isEqualTo(CORRELATION_ID);
        assertThat(call.getErpSystem()).isEqualTo(ErpSystem.ECC);
        assertThat(call.getCallMode()).isEqualTo(CallMode.PRIMARY);
        assertThat(call.getMigrationPhase()).isEqualTo(MigrationPhase.SHADOW);
        assertThat(call.getOutcome()).isEqualTo(CallOutcome.SUCCESS);
        assertThat(call.getPayloadHash()).isEqualTo(serializer.sha256Hex(serializer.toJson(ORDER)));
        // MySQL reformats JSON columns, so we compare the order and not the text
        assertThat(serializer.toJson(serializer.fromJson(call.getCanonicalPayload()))).isEqualTo(serializer.toJson(ORDER));
        assertThat(call.getRawPayload()).contains("0004500123");
        assertThat(call.getErrorCode()).isNull();
    }

    @Test
    void createdAt_isStoredInUtc() throws Exception {
        when(adapter.fetch("4500123")).thenReturn(new ErpFetchResult(RAW_JSON, ORDER));

        callAdapter(200);
        onlyRow();

        // Asked to MySQL itself: reconciliation (P10) compares created_at with UTC_TIMESTAMP
        Long ageInSeconds = jdbc.queryForObject(
                "SELECT ABS(TIMESTAMPDIFF(SECOND, created_at, UTC_TIMESTAMP(3))) FROM erp_call", Long.class);
        assertThat(ageInSeconds).isLessThan(60);
    }

    @Test
    void notFound_isRecordedWithoutPayload() throws Exception {
        when(adapter.fetch("4500123")).thenThrow(new OrderNotFoundException("4500123"));

        callAdapter(404);

        ErpCall call = onlyRow();
        assertThat(call.getOutcome()).isEqualTo(CallOutcome.NOT_FOUND);
        assertThat(call.getErrorCode()).isEqualTo("OrderNotFoundException");
        assertThat(call.getCanonicalPayload()).isNull();
        assertThat(call.getRawPayload()).isNull();
    }

    @Test
    void unmappable_keepsTheRawPayloadAsEvidence() throws Exception {
        when(adapter.fetch("4500123"))
                .thenThrow(UnmappableOrderException.forField("VRKME", "XXX", null).withRawPayload(RAW_JSON));

        callAdapter(422);

        ErpCall call = onlyRow();
        assertThat(call.getOutcome()).isEqualTo(CallOutcome.UNMAPPABLE);
        assertThat(call.getErrorMessage()).contains("VRKME");
        assertThat(call.getRawPayload()).contains("0004500123");
    }

    @Test
    void sameCorrelationIdTwice_givesOneRowAndNoFailure() throws Exception {
        when(adapter.fetch("4500123")).thenReturn(new ErpFetchResult(RAW_JSON, ORDER));
        double failuresBefore = meters.get("erp.call.record.failures").counter().count();

        callAdapter(200);
        callAdapter(200);

        onlyRow();
        assertThat(meters.get("erp.call.record.failures").counter().count()).isEqualTo(failuresBefore);
    }

    private void callAdapter(int expectedStatus) throws Exception {
        expectedTasks++;
        mvc.perform(get("/internal/orders/BE01/4500123")
                        .header("X-Correlation-Id", CORRELATION_ID)
                        .header("X-Migration-Phase", "SHADOW")
                        .header("X-Call-Mode", "PRIMARY"))
                .andExpect(status().is(expectedStatus));
    }

    /** Recording runs in the background: wait until one task per call is finished. */
    private ErpCall onlyRow() {
        await().until(() -> completedTasks() == expectedTasks);
        List<ErpCall> rows = repository.findAll();
        assertThat(rows).hasSize(1);
        return rows.getFirst();
    }

    private long completedTasks() {
        return erpCallExecutor.getThreadPoolExecutor().getCompletedTaskCount();
    }
}

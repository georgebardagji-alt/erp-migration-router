package com.bardaghji.erpmigration.reconciliation;

import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import com.bardaghji.erpmigration.contract.CallOutcome;
import com.bardaghji.erpmigration.reconciliation.comparison.DiscrepancyType;
import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;
import com.bardaghji.erpmigration.reconciliation.engine.CallPair;
import com.bardaghji.erpmigration.reconciliation.engine.ErpCallView;
import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationResult;
import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationService;
import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;
import com.bardaghji.erpmigration.reconciliation.engine.ResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** From the recorded calls to the HTTP answer, on a real MySQL. The scheduler is replaced by direct calls. */
@SpringBootTest(properties = {"reconciliation.batch-delay=1h", "reconciliation.batch-size=3",
        "reconciliation.cutover-criteria.min-orders=2"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReconciliationTests {

    private static final int SETTLED = 60;   // seconds ago: older than the grace period of 30 s

    @Autowired
    private AdapterDatabase adapter;

    @Autowired
    private ReconciliationService service;

    @Autowired
    private ResultRepository results;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void emptyTables() {
        adapter.clear();
        jdbc.sql("DELETE FROM reconciliation_result").update();
    }

    @Test
    void givesOneConclusionPerRequest() throws Exception {
        adapter.primarySucceeded(id(1), order("4500123", "50.00"), SETTLED);
        adapter.shadowSucceeded(id(1), order("4500123", "50.00"), SETTLED);
        adapter.primarySucceeded(id(2), order("4500127", "125.00"), SETTLED);
        adapter.shadowSucceeded(id(2), order("4500127", "125.01"), SETTLED);
        adapter.primarySucceeded(id(3), order("4500129", "50.00"), SETTLED);
        adapter.shadowFailed(id(3), order("4500129", "50.00"), CallOutcome.UNMAPPABLE, "Unknown unit 'KAR'", SETTLED);
        adapter.primarySucceeded(id(4), order("4500124", "125.00"), SETTLED);
        adapter.primaryFailed(id(5), order("4500125", "225.00"), CallOutcome.ERP_UNAVAILABLE, SETTLED);

        assertThat(service.reconcilePending()).isEqualTo(5);

        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "BE01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("NOT_READY"))
                .andExpect(jsonPath("$.distinctOrders").value(4))
                .andExpect(jsonPath("$.matchRatePct").value(25.0))
                .andExpect(jsonPath("$.results.MATCH").value(1))
                .andExpect(jsonPath("$.results.MISMATCH").value(1))
                .andExpect(jsonPath("$.results.SHADOW_ERROR").value(1))
                .andExpect(jsonPath("$.results.MISSING_SHADOW").value(1))
                .andExpect(jsonPath("$.results.PRIMARY_ERROR").value(1))
                .andExpect(jsonPath("$.topDiscrepancies[0].field").value("totalAmount"));
        mvc.perform(get("/api/v1/reconciliation/results").param("warehouse", "BE01").param("status", "MISMATCH"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].correlationId").value(id(2)))
                .andExpect(jsonPath("$[0].discrepancies[0].eccValue").value("125"))
                .andExpect(jsonPath("$[0].discrepancies[0].s4Value").value("125.01"));
        mvc.perform(get("/api/v1/reconciliation/results").param("warehouse", "BE01").param("status", "SHADOW_ERROR"))
                .andExpect(jsonPath("$[0].error").value("UNMAPPABLE: Unknown unit 'KAR'"));
    }

    @Test
    void ready_whenEnoughOrdersMatch() throws Exception {
        matchingCalls(1, "4500123", SETTLED);
        matchingCalls(2, "4500124", SETTLED);

        service.reconcilePending();

        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "BE01"))
                .andExpect(jsonPath("$.verdict").value("READY"))
                .andExpect(jsonPath("$.reasons").isEmpty());
    }

    @Test
    void readingTheSameOrderTwiceCountsAsOneOrder() throws Exception {
        matchingCalls(1, "4500123", SETTLED);
        matchingCalls(2, "4500123", SETTLED);

        service.reconcilePending();

        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "BE01"))
                .andExpect(jsonPath("$.distinctOrders").value(1))
                .andExpect(jsonPath("$.verdict").value("NOT_READY"));
    }

    @Test
    void aResultIsNeverSavedWithoutItsDifferences() {
        ErpCallView call = new ErpCallView(1, CallOutcome.SUCCESS, "{}", "hash", null);
        CallPair pair = new CallPair(id(1), "BE01", "4500123", Instant.now(), call, call);
        FieldDiff refused = new FieldDiff("x".repeat(101), "path", DiscrepancyType.VALUE_DIFF, "1", "2");

        assertThatThrownBy(() -> results.save(
                new ReconciliationResult(pair, ReconciliationStatus.MISMATCH, List.of(refused), null)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM reconciliation_result").query(Long.class).single()).isZero();
    }

    @Test
    void since_ignoresTheErrorsBeforeAFix() throws Exception {
        adapter.primarySucceeded(id(1), order("4500129", "50.00"), 3600);
        adapter.shadowFailed(id(1), order("4500129", "50.00"), CallOutcome.UNMAPPABLE, "Unknown unit 'KAR'", 3600);
        matchingCalls(2, "4500129", SETTLED);
        matchingCalls(3, "4500123", SETTLED);
        service.reconcilePending();

        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "BE01"))
                .andExpect(jsonPath("$.verdict").value("NOT_READY"));
        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "BE01")
                        .param("since", Instant.now().minusSeconds(600).toString()))
                .andExpect(jsonPath("$.verdict").value("READY"));
    }

    @Test
    void secondRunAddsNothing() {
        matchingCalls(1, "4500123", SETTLED);

        assertThat(service.reconcilePending()).isEqualTo(1);
        assertThat(service.reconcilePending()).isZero();
    }

    @Test
    void leavesTimeToTheShadowCallToArrive() {
        adapter.primarySucceeded(id(1), order("4500123", "50.00"), 5);

        assertThat(service.reconcilePending()).isZero();
    }

    @Test
    void readsEveryBatch_notOnlyTheFirst() {
        for (int i = 1; i <= 7; i++) {
            matchingCalls(i, "450012" + i, SETTLED);
        }

        assertThat(service.reconcilePending()).isEqualTo(7);   // batch size: 3
    }

    @Test
    void ignoresWarehousesAlreadyOnS4() {
        adapter.primaryOfCutoverWarehouse(id(1), order("4500123", "50.00"), SETTLED);

        assertThat(service.reconcilePending()).isZero();
    }

    @Test
    void cannotWriteInTheTableOfTheAdapter() {
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM integration.erp_call").update())
                .isInstanceOf(DataAccessException.class)
                .hasStackTraceContaining("DELETE command denied");
    }

    @Test
    void invalidRequests_return400WithTheCorrelationId() throws Exception {
        mvc.perform(get("/api/v1/reconciliation/readiness").param("warehouse", "be 1").header("X-Correlation-Id", id(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.correlationId").value(id(1)));
        mvc.perform(get("/api/v1/reconciliation/results").param("warehouse", "BE01").param("status", "WRONG"))
                .andExpect(status().isBadRequest());
    }

    private void matchingCalls(int number, String orderId, int secondsAgo) {
        adapter.primarySucceeded(id(number), order(orderId, "50.00"), secondsAgo);
        adapter.shadowSucceeded(id(number), order(orderId, "50.00"), secondsAgo);
    }

    private static String id(int number) {
        return "%032d".formatted(number);
    }

    private static CanonicalOrder order(String orderId, String total) {
        return new CanonicalOrder(orderId, "100123", LocalDate.of(2026, 9, 20), new BigDecimal(total), "EUR",
                OrderStatus.OPEN, List.of(new CanonicalOrderItem(10, "MAT-001", new BigDecimal("2"), "EA")));
    }
}

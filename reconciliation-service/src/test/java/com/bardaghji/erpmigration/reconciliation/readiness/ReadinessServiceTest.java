package com.bardaghji.erpmigration.reconciliation.readiness;

import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus.MATCH;
import static com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus.MISMATCH;
import static com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus.MISSING_SHADOW;
import static com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus.PRIMARY_ERROR;
import static com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus.SHADOW_ERROR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReadinessServiceTest {

    private static final Instant SINCE = Instant.parse("2027-01-01T00:00:00Z");

    private final ReportRepository reports = mock(ReportRepository.class);
    private final ReadinessService service =
            new ReadinessService(reports, new CutoverCriteria(500, new BigDecimal("99.5")));

    @Test
    void ready_atExactlyTheTwoLimits() {
        WarehouseReadiness readiness = readiness(500, Map.of(MATCH, 995L, MISMATCH, 5L));

        assertThat(readiness.verdict()).isEqualTo(Verdict.READY);
        assertThat(readiness.reasons()).isEmpty();
        assertThat(readiness.matchRatePct()).isEqualByComparingTo("99.50");
    }

    @Test
    void theMatchRateIsNeverRoundedUp() {
        // 99.496 %
        WarehouseReadiness readiness = readiness(500, Map.of(MATCH, 99_496L, MISMATCH, 504L));

        assertThat(readiness.verdict()).isEqualTo(Verdict.NOT_READY);
        assertThat(readiness.reasons()).containsExactly("Match rate is 99.49 %, at least 99.5 % needed");
    }

    @Test
    void readingFewOrdersManyTimesIsNotAProof() {
        WarehouseReadiness readiness = readiness(3, Map.of(MATCH, 10_000L));

        assertThat(readiness.verdict()).isEqualTo(Verdict.NOT_READY);
        assertThat(readiness.reasons()).containsExactly("3 different orders compared, at least 500 needed");
    }

    @Test
    void shadowProblemsCountAgainstS4_butEccFailuresDoNot() {
        WarehouseReadiness readiness = readiness(600,
                Map.of(MATCH, 90L, SHADOW_ERROR, 5L, MISSING_SHADOW, 5L, PRIMARY_ERROR, 900L));

        assertThat(readiness.matchRatePct()).isEqualByComparingTo("90.00");
    }

    @Test
    void noTraffic_isNotReady() {
        WarehouseReadiness readiness = readiness(0, Map.of());

        assertThat(readiness.verdict()).isEqualTo(Verdict.NOT_READY);
        assertThat(readiness.matchRatePct()).isNull();
    }

    private WarehouseReadiness readiness(long orders, Map<ReconciliationStatus, Long> results) {
        Map<ReconciliationStatus, Long> counts = new EnumMap<>(ReconciliationStatus.class);
        for (ReconciliationStatus status : ReconciliationStatus.values()) {
            counts.put(status, results.getOrDefault(status, 0L));
        }
        when(reports.countByStatus("BE01", SINCE)).thenReturn(counts);
        when(reports.countComparedOrders("BE01", SINCE)).thenReturn(orders);
        when(reports.topDiscrepancies("BE01", SINCE)).thenReturn(List.of());
        return service.readiness("BE01", SINCE);
    }
}

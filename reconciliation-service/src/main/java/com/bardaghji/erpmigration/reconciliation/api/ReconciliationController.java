package com.bardaghji.erpmigration.reconciliation.api;

import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;
import com.bardaghji.erpmigration.reconciliation.readiness.ReadinessService;
import com.bardaghji.erpmigration.reconciliation.readiness.ReportRepository;
import com.bardaghji.erpmigration.reconciliation.readiness.ResultDetail;
import com.bardaghji.erpmigration.reconciliation.readiness.WarehouseReadiness;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reconciliation")
class ReconciliationController {

    private static final Duration DEFAULT_WINDOW = Duration.ofDays(7);
    private static final int PAGE_SIZE = 50;
    private static final String WAREHOUSE_CODE = "[A-Z0-9]{4}";

    private final ReadinessService readinessService;
    private final ReportRepository reports;

    ReconciliationController(ReadinessService readinessService, ReportRepository reports) {
        this.readinessService = readinessService;
        this.reports = reports;
    }

    /**
     * since: start of the measure, the last 7 days by default. After a fix, pass the time of the fix:
     * the errors it solved no longer count, but the minimum number of orders must be proven again.
     */
    @GetMapping("/readiness")
    WarehouseReadiness readiness(@RequestParam @Pattern(regexp = WAREHOUSE_CODE) String warehouse,
                                 @RequestParam(required = false) Instant since) {
        return readinessService.readiness(warehouse, since != null ? since : Instant.now().minus(DEFAULT_WINDOW));
    }

    @GetMapping("/results")
    List<ResultDetail> results(@RequestParam @Pattern(regexp = WAREHOUSE_CODE) String warehouse,
                               @RequestParam(required = false) ReconciliationStatus status,
                               @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page) {
        return reports.findResults(warehouse, status, page, PAGE_SIZE);
    }
}

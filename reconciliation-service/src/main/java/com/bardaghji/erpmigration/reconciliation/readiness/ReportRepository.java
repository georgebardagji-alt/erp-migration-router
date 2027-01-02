package com.bardaghji.erpmigration.reconciliation.readiness;

import com.bardaghji.erpmigration.reconciliation.comparison.DiscrepancyType;
import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;
import com.bardaghji.erpmigration.reconciliation.engine.ReconciliationStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read side: the figures behind the verdict and the details behind the figures. */
@Repository
public class ReportRepository {

    private final JdbcClient jdbc;

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Map<ReconciliationStatus, Long> countByStatus(String warehouse, Instant since) {
        Map<ReconciliationStatus, Long> counts = new EnumMap<>(ReconciliationStatus.class);
        for (ReconciliationStatus status : ReconciliationStatus.values()) {
            counts.put(status, 0L);
        }
        jdbc.sql("""
                SELECT status, COUNT(*) AS total
                FROM   reconciliation_result
                WHERE  warehouse_code = :warehouse AND primary_recorded_at >= :since
                GROUP  BY status
                """)
                .param("warehouse", warehouse)
                .param("since", Timestamp.from(since))
                .query(row -> {
                    counts.put(ReconciliationStatus.valueOf(row.getString("status")), row.getLong("total"));
                });
        return counts;
    }

    public long countComparedOrders(String warehouse, Instant since) {
        return jdbc.sql("""
                SELECT COUNT(DISTINCT order_id)
                FROM   reconciliation_result
                WHERE  warehouse_code = :warehouse AND primary_recorded_at >= :since
                  AND  status <> 'PRIMARY_ERROR'
                """)
                .param("warehouse", warehouse)
                .param("since", Timestamp.from(since))
                .query(Long.class)
                .single();
    }

    public List<FieldCount> topDiscrepancies(String warehouse, Instant since) {
        return jdbc.sql("""
                SELECT d.field_name, COUNT(*) AS occurrences
                FROM   field_discrepancy d
                JOIN   reconciliation_result r ON r.id = d.result_id
                WHERE  r.warehouse_code = :warehouse AND r.primary_recorded_at >= :since
                GROUP  BY d.field_name
                ORDER  BY occurrences DESC, d.field_name
                LIMIT  5
                """)
                .param("warehouse", warehouse)
                .param("since", Timestamp.from(since))
                .query((row, index) -> new FieldCount(row.getString("field_name"), row.getLong("occurrences")))
                .list();
    }

    /** Most recent first. */
    public List<ResultDetail> findResults(String warehouse, ReconciliationStatus status, int page, int pageSize) {
        Map<Long, List<FieldDiff>> diffsByResult = new HashMap<>();
        List<ResultDetail> results = jdbc.sql("""
                SELECT id, correlation_id, order_id, status, error_summary, primary_recorded_at
                FROM   reconciliation_result
                WHERE  warehouse_code = :warehouse AND (:status IS NULL OR status = :status)
                ORDER  BY primary_recorded_at DESC, id DESC
                LIMIT  :pageSize OFFSET :offset
                """)
                .param("warehouse", warehouse)
                .param("status", status == null ? null : status.name())
                .param("pageSize", pageSize)
                .param("offset", (long) page * pageSize)
                .query((row, index) -> new ResultDetail(
                        row.getString("correlation_id"),
                        row.getString("order_id"),
                        ReconciliationStatus.valueOf(row.getString("status")),
                        row.getString("error_summary"),
                        row.getTimestamp("primary_recorded_at").toInstant(),
                        diffsByResult.computeIfAbsent(row.getLong("id"), id -> new ArrayList<>())))
                .list();
        if (!diffsByResult.isEmpty()) {
            jdbc.sql("""
                    SELECT result_id, field_name, field_path, discrepancy_type, ecc_value, s4_value
                    FROM   field_discrepancy
                    WHERE  result_id IN (:ids)
                    ORDER  BY id
                    """)
                    .param("ids", diffsByResult.keySet())
                    .query(row -> {
                        diffsByResult.get(row.getLong("result_id")).add(new FieldDiff(
                                row.getString("field_name"),
                                row.getString("field_path"),
                                DiscrepancyType.valueOf(row.getString("discrepancy_type")),
                                row.getString("ecc_value"),
                                row.getString("s4_value")));
                    });
        }
        return results;
    }
}

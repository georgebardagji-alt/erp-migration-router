package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.reconciliation.comparison.FieldDiff;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

@Repository
public class ResultRepository {

    private static final int MAX_TEXT_LENGTH = 500;

    private final JdbcClient jdbc;

    public ResultRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One transaction per request: a result is never saved without its differences. */
    @Transactional
    public void save(ReconciliationResult result) {
        CallPair pair = result.pair();
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO reconciliation_result (correlation_id, warehouse_code, order_id, primary_call_id,
                    shadow_call_id, status, discrepancy_count, error_summary, primary_recorded_at)
                VALUES (:correlationId, :warehouse, :orderId, :primaryId, :shadowId, :status, :count, :error, :recordedAt)
                """)
                .param("correlationId", pair.correlationId())
                .param("warehouse", pair.warehouseCode())
                .param("orderId", pair.orderId())
                .param("primaryId", pair.primary().id())
                .param("shadowId", pair.shadow() == null ? null : pair.shadow().id())
                .param("status", result.status().name())
                .param("count", result.diffs().size())
                .param("error", truncate(result.errorSummary()))
                .param("recordedAt", Timestamp.from(pair.recordedAt()))
                .update(key);
        for (FieldDiff diff : result.diffs()) {
            jdbc.sql("""
                    INSERT INTO field_discrepancy (result_id, field_name, field_path, discrepancy_type, ecc_value, s4_value)
                    VALUES (:resultId, :name, :path, :type, :ecc, :s4)
                    """)
                    .param("resultId", key.getKey())
                    .param("name", diff.fieldName())
                    .param("path", diff.fieldPath())
                    .param("type", diff.type().name())
                    .param("ecc", truncate(diff.eccValue()))
                    .param("s4", truncate(diff.s4Value()))
                    .update();
        }
    }

    private static String truncate(String text) {
        return text == null || text.length() <= MAX_TEXT_LENGTH ? text : text.substring(0, MAX_TEXT_LENGTH);
    }
}

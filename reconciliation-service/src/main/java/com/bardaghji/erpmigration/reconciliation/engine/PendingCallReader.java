package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;

/** Reads the calls recorded by order-adapter. Plain SQL on purpose: this table is another service's contract. */
@Repository
public class PendingCallReader {

    // r.id IS NULL keeps only the requests without a result yet (anti-join).
    // The 7 days keep the scan short. A service stopped for longer leaves the older calls unreconciled.
    private static final String PENDING = """
            SELECT p.correlation_id, p.warehouse_code, p.order_id, p.created_at,
                   p.id AS p_id, p.outcome AS p_outcome, p.canonical_payload AS p_payload,
                   p.payload_hash AS p_hash, p.error_message AS p_error,
                   s.id AS s_id, s.outcome AS s_outcome, s.canonical_payload AS s_payload,
                   s.payload_hash AS s_hash, s.error_message AS s_error
            FROM   integration.erp_call p
            LEFT   JOIN integration.erp_call s
                   ON s.correlation_id = p.correlation_id AND s.erp_system = 'S4'
            LEFT   JOIN reconciliation_result r
                   ON r.correlation_id = p.correlation_id
            WHERE  p.call_mode = 'PRIMARY'
              AND  p.migration_phase = 'SHADOW'
              AND  p.created_at <  UTC_TIMESTAMP(3) - INTERVAL :graceSeconds SECOND
              AND  p.created_at >= UTC_TIMESTAMP(3) - INTERVAL 7 DAY
              AND  r.id IS NULL
            ORDER  BY p.created_at
            LIMIT  :limit
            """;

    private final JdbcClient jdbc;

    public PendingCallReader(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CallPair> findPending(Duration gracePeriod, int limit) {
        return jdbc.sql(PENDING)
                .param("graceSeconds", gracePeriod.toSeconds())
                .param("limit", limit)
                .query((row, index) -> new CallPair(
                        row.getString("correlation_id"),
                        row.getString("warehouse_code"),
                        row.getString("order_id"),
                        row.getTimestamp("created_at").toInstant(),
                        call(row, "p_"),
                        row.getObject("s_id") == null ? null : call(row, "s_")))
                .list();
    }

    private static ErpCallView call(ResultSet row, String prefix) throws SQLException {
        return new ErpCallView(
                row.getLong(prefix + "id"),
                CallOutcome.valueOf(row.getString(prefix + "outcome")),
                row.getString(prefix + "payload"),
                row.getString(prefix + "hash"),
                row.getString(prefix + "error"));
    }
}

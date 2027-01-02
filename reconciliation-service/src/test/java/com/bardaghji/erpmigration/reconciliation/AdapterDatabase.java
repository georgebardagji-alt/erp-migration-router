package com.bardaghji.erpmigration.reconciliation;

import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import com.bardaghji.erpmigration.contract.CallOutcome;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Writes erp_call rows as order-adapter does, with its own database user: reconciliation can only read them. */
public class AdapterDatabase {

    private final JdbcClient jdbc;
    private final CanonicalSerializer serializer = new CanonicalSerializer();

    public AdapterDatabase(String url, String username, String password) {
        this.jdbc = JdbcClient.create(new DriverManagerDataSource(url, username, password));
    }

    public void clear() {
        jdbc.sql("DELETE FROM integration.erp_call").update();
    }

    public void primarySucceeded(String correlationId, CanonicalOrder order, int secondsAgo) {
        insert(correlationId, "ECC", "PRIMARY", "SHADOW", order, CallOutcome.SUCCESS, null, secondsAgo);
    }

    public void primaryFailed(String correlationId, CanonicalOrder order, CallOutcome outcome, int secondsAgo) {
        insert(correlationId, "ECC", "PRIMARY", "SHADOW", order, outcome, "ECC call failed", secondsAgo);
    }

    public void shadowSucceeded(String correlationId, CanonicalOrder order, int secondsAgo) {
        insert(correlationId, "S4", "SHADOW", "SHADOW", order, CallOutcome.SUCCESS, null, secondsAgo);
    }

    public void shadowFailed(String correlationId, CanonicalOrder order, CallOutcome outcome, String error, int secondsAgo) {
        insert(correlationId, "S4", "SHADOW", "SHADOW", order, outcome, error, secondsAgo);
    }

    public void primaryOfCutoverWarehouse(String correlationId, CanonicalOrder order, int secondsAgo) {
        insert(correlationId, "S4", "PRIMARY", "CUTOVER", order, CallOutcome.SUCCESS, null, secondsAgo);
    }

    private void insert(String correlationId, String erp, String mode, String phase, CanonicalOrder order,
                        CallOutcome outcome, String error, int secondsAgo) {
        String json = outcome == CallOutcome.SUCCESS ? serializer.toJson(order) : null;
        jdbc.sql("""
                INSERT INTO integration.erp_call (correlation_id, erp_system, call_mode, migration_phase, warehouse_code,
                    order_id, outcome, canonical_payload, payload_hash, error_message, latency_ms, created_at)
                VALUES (:id, :erp, :mode, :phase, 'BE01', :orderId, :outcome, :json, :hash, :error, 5,
                    UTC_TIMESTAMP(3) - INTERVAL :secondsAgo SECOND)
                """)
                .param("id", correlationId)
                .param("erp", erp)
                .param("mode", mode)
                .param("phase", phase)
                .param("orderId", order.orderId())
                .param("outcome", outcome.name())
                .param("json", json)
                .param("hash", json == null ? null : serializer.sha256Hex(json))
                .param("error", error)
                .param("secondsAgo", secondsAgo)
                .update();
    }
}

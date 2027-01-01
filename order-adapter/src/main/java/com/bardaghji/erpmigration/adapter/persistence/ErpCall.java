package com.bardaghji.erpmigration.adapter.persistence;

import com.bardaghji.erpmigration.adapter.domain.IntegrationException;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.CallOutcome;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * One ERP call, written once and never changed. Only the two factories can build it, so a success without
 * a canonical order, or a failure with one, cannot exist (same rule as ck_erp_call_success_payload).
 */
@Entity
@Table(name = "erp_call")
public class ErpCall {

    private static final int MAX_CLIENT_ID = 64;
    private static final int MAX_ERROR_MESSAGE = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 32)
    private String correlationId;

    @Enumerated(EnumType.STRING)
    private ErpSystem erpSystem;

    @Enumerated(EnumType.STRING)
    private CallMode callMode;

    @Enumerated(EnumType.STRING)
    private MigrationPhase migrationPhase;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 4)
    private String warehouseCode;

    private String orderId;

    private String clientId;

    @Enumerated(EnumType.STRING)
    private CallOutcome outcome;

    @JdbcTypeCode(SqlTypes.JSON)
    private String canonicalPayload;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 64)
    private String payloadHash;

    @JdbcTypeCode(SqlTypes.JSON)
    private String rawPayload;

    private String errorCode;

    private String errorMessage;

    private int latencyMs;

    private Instant createdAt;

    protected ErpCall() {}   // for JPA

    private ErpCall(RequestContext context, ErpSystem erpSystem, CallOutcome outcome, String rawPayload,
                    long latencyMs, Instant calledAt) {
        this.correlationId = context.correlationId();
        this.erpSystem = erpSystem;
        this.callMode = context.mode();
        this.migrationPhase = context.phase();
        this.warehouseCode = context.warehouseCode();
        this.orderId = context.orderId();
        this.clientId = truncate(context.clientId(), MAX_CLIENT_ID);
        this.outcome = outcome;
        this.rawPayload = rawPayload;
        this.latencyMs = Math.toIntExact(latencyMs);
        this.createdAt = calledAt;
    }

    public static ErpCall success(RequestContext context, ErpSystem erpSystem, String canonicalPayload,
                                  String payloadHash, String rawPayload, long latencyMs, Instant calledAt) {
        ErpCall call = new ErpCall(context, erpSystem, CallOutcome.SUCCESS, rawPayload, latencyMs, calledAt);
        call.canonicalPayload = canonicalPayload;
        call.payloadHash = payloadHash;
        return call;
    }

    public static ErpCall failure(RequestContext context, ErpSystem erpSystem, IntegrationException ex,
                                  long latencyMs, Instant calledAt) {
        ErpCall call = new ErpCall(context, erpSystem, ex.outcome(), ex.rawPayload(), latencyMs, calledAt);
        call.errorCode = ex.getClass().getSimpleName();
        call.errorMessage = truncate(ex.getMessage(), MAX_ERROR_MESSAGE);
        return call;
    }

    private static String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public String getCorrelationId() { return correlationId; }
    public ErpSystem getErpSystem() { return erpSystem; }
    public CallMode getCallMode() { return callMode; }
    public MigrationPhase getMigrationPhase() { return migrationPhase; }
    public String getOrderId() { return orderId; }
    public CallOutcome getOutcome() { return outcome; }
    public String getCanonicalPayload() { return canonicalPayload; }
    public String getPayloadHash() { return payloadHash; }
    public String getRawPayload() { return rawPayload; }
    public String getErrorCode() { return errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }
}

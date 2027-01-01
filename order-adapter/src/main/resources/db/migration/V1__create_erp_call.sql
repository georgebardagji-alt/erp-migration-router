-- One row per ERP call, primary and shadow: audit log, input of the reconciliation, debugging trail.
-- Created here, used from P6 on.
CREATE TABLE erp_call (
    id                 BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    correlation_id     CHAR(32)         CHARACTER SET ascii NOT NULL,
    erp_system         VARCHAR(4)       NOT NULL,
    call_mode          VARCHAR(7)       NOT NULL,
    migration_phase    VARCHAR(7)       NOT NULL,
    warehouse_code     CHAR(4)          NOT NULL,
    order_id           VARCHAR(10)      NOT NULL,
    client_id          VARCHAR(64)      NULL,
    outcome            VARCHAR(20)      NOT NULL,
    canonical_payload  JSON             NULL,
    payload_hash       CHAR(64)         CHARACTER SET ascii NULL,
    raw_payload        JSON             NULL,
    error_code         VARCHAR(50)      NULL,
    error_message      VARCHAR(1000)    NULL,
    latency_ms         INT UNSIGNED     NOT NULL,
    created_at         DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    CONSTRAINT pk_erp_call PRIMARY KEY (id),
    CONSTRAINT uk_erp_call_correlation UNIQUE (correlation_id, erp_system),

    CONSTRAINT ck_erp_call_erp_system CHECK (erp_system IN ('ECC', 'S4')),
    CONSTRAINT ck_erp_call_call_mode  CHECK (call_mode IN ('PRIMARY', 'SHADOW')),
    CONSTRAINT ck_erp_call_phase      CHECK (migration_phase IN ('LEGACY', 'SHADOW', 'CUTOVER')),
    CONSTRAINT ck_erp_call_outcome    CHECK (outcome IN
        ('SUCCESS', 'NOT_FOUND', 'UNMAPPABLE', 'ERP_UNAVAILABLE', 'REJECTED')),
    -- a successful call always has a canonical result; a failed one never does
    CONSTRAINT ck_erp_call_success_payload CHECK (
        (outcome = 'SUCCESS'  AND canonical_payload IS NOT NULL AND payload_hash IS NOT NULL)
     OR (outcome <> 'SUCCESS' AND canonical_payload IS NULL     AND payload_hash IS NULL)),
    -- shadow calls only exist for SHADOW warehouses, and only against S/4
    CONSTRAINT ck_erp_call_shadow_consistency CHECK (
        call_mode = 'PRIMARY' OR (migration_phase = 'SHADOW' AND erp_system = 'S4')),

    INDEX ix_erp_call_pending   (call_mode, migration_phase, created_at),
    INDEX ix_erp_call_wh_time   (warehouse_code, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- One row per reconciled request. primary_call_id and shadow_call_id point to integration.erp_call, without a
-- foreign key: that table belongs to order-adapter, which must stay free to purge or change it.
CREATE TABLE reconciliation_result (
    id                   BIGINT UNSIGNED    NOT NULL AUTO_INCREMENT,
    correlation_id       CHAR(32)           CHARACTER SET ascii NOT NULL,
    warehouse_code       CHAR(4)            NOT NULL,
    order_id             VARCHAR(10)        NOT NULL,
    primary_call_id      BIGINT UNSIGNED    NOT NULL,
    shadow_call_id       BIGINT UNSIGNED    NULL,
    status               VARCHAR(15)        NOT NULL,
    discrepancy_count    SMALLINT UNSIGNED  NOT NULL DEFAULT 0,
    error_summary        VARCHAR(500)       NULL,
    primary_recorded_at  DATETIME(3)        NOT NULL,   -- when the traffic happened: readiness windows use it
    reconciled_at        DATETIME(3)        NOT NULL DEFAULT (UTC_TIMESTAMP(3)),

    CONSTRAINT pk_reconciliation_result PRIMARY KEY (id),
    -- a request is reconciled once, even if two instances run at the same time
    CONSTRAINT uk_reconciliation_result_correlation UNIQUE (correlation_id),
    CONSTRAINT ck_reconciliation_result_status CHECK (status IN
        ('MATCH', 'MISMATCH', 'SHADOW_ERROR', 'MISSING_SHADOW', 'PRIMARY_ERROR')),
    CONSTRAINT ck_reconciliation_result_shadow CHECK (
        (status = 'MISSING_SHADOW' AND shadow_call_id IS NULL)
     OR (status IN ('MATCH', 'MISMATCH', 'SHADOW_ERROR') AND shadow_call_id IS NOT NULL)
     OR  status = 'PRIMARY_ERROR'),
    CONSTRAINT ck_reconciliation_result_count CHECK (
        (status = 'MISMATCH' AND discrepancy_count > 0) OR (status <> 'MISMATCH' AND discrepancy_count = 0)),

    INDEX ix_reconciliation_result_wh_time (warehouse_code, primary_recorded_at, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

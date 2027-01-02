-- field_path says where the difference is (items[20].unit); field_name says which kind it is (items[].unit),
-- so that one mapping error found on 300 orders is counted as one problem, 300 times.
CREATE TABLE field_discrepancy (
    id                BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    result_id         BIGINT UNSIGNED  NOT NULL,
    field_name        VARCHAR(100)     NOT NULL,
    field_path        VARCHAR(200)     NOT NULL,
    discrepancy_type  VARCHAR(15)      NOT NULL,
    ecc_value         VARCHAR(500)     NULL,
    s4_value          VARCHAR(500)     NULL,

    CONSTRAINT pk_field_discrepancy PRIMARY KEY (id),
    CONSTRAINT fk_field_discrepancy_result FOREIGN KEY (result_id)
        REFERENCES reconciliation_result (id) ON DELETE CASCADE,
    CONSTRAINT ck_field_discrepancy_type CHECK (discrepancy_type IN
        ('VALUE_DIFF', 'MISSING_IN_S4', 'MISSING_IN_ECC')),

    INDEX ix_field_discrepancy_field (field_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

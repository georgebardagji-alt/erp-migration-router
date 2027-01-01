-- Unit-of-measure codes of each ERP → canonical unit.
-- In the database and not in code: a mapping gap is fixed by inserting a row, without a redeploy.
CREATE TABLE uom_mapping (
    erp_system      VARCHAR(4)    NOT NULL,
    source_unit     VARCHAR(3)    NOT NULL,
    canonical_unit  VARCHAR(3)    NOT NULL,
    description     VARCHAR(100)  NULL,
    updated_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),

    CONSTRAINT pk_uom_mapping PRIMARY KEY (erp_system, source_unit),
    CONSTRAINT ck_uom_mapping_erp_system CHECK (erp_system IN ('ECC', 'S4'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

INSERT INTO uom_mapping (erp_system, source_unit, canonical_unit, description) VALUES
    ('ECC', 'EA',  'EA',  'Each'),
    ('ECC', 'CT',  'CT',  'Carton'),
    ('ECC', 'PAL', 'PAL', 'Pallet'),
    ('S4',  'ST',  'EA',  'Piece (S/4 internal code)'),
    ('S4',  'PAL', 'PAL', 'Pallet');
-- ('S4', 'KAR', 'CT') is missing on purpose: it is the mapping gap that reconciliation must reveal (demo).

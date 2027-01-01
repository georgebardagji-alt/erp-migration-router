package com.bardaghji.erpmigration.adapter.persistence;

import com.bardaghji.erpmigration.contract.ErpSystem;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Composite primary key: the same code can mean different units in ECC and S/4. */
@Embeddable
public record UomMappingId(
        @Enumerated(EnumType.STRING) @Column(name = "erp_system", length = 4) ErpSystem erpSystem,
        @Column(name = "source_unit", length = 3) String sourceUnit) {}

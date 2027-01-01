package com.bardaghji.erpmigration.adapter.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Configuration row, read-only for the application: rows are added with SQL. */
@Entity
@Immutable
@Table(name = "uom_mapping")
public class UomMapping {

    @EmbeddedId
    private UomMappingId id;

    @Column(name = "canonical_unit", nullable = false, length = 3)
    private String canonicalUnit;

    protected UomMapping() {}   // for JPA

    public UomMapping(UomMappingId id, String canonicalUnit) {
        this.id = id;
        this.canonicalUnit = canonicalUnit;
    }

    public UomMappingId getId() {
        return id;
    }

    public String getCanonicalUnit() {
        return canonicalUnit;
    }
}

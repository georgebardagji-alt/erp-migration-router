package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.persistence.UomMapping;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingId;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingRepository;
import com.bardaghji.erpmigration.contract.ErpSystem;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The real service on top of a stubbed table holding the rows the mapper tests need. */
public final class UomTestData {

    private UomTestData() {}

    public static UomMappingService units() {
        UomMappingRepository repository = mock(UomMappingRepository.class);
        row(repository, ErpSystem.ECC, "EA", "EA");
        row(repository, ErpSystem.ECC, "CT", "CT");
        row(repository, ErpSystem.S4, "ST", "EA");
        return new UomMappingService(repository);
    }

    static void row(UomMappingRepository repository, ErpSystem erpSystem, String sourceUnit, String canonicalUnit) {
        UomMappingId id = new UomMappingId(erpSystem, sourceUnit);
        when(repository.findById(id)).thenReturn(Optional.of(new UomMapping(id, canonicalUnit)));
    }
}

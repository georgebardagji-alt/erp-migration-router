package com.bardaghji.erpmigration.adapter;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import com.bardaghji.erpmigration.contract.ErpSystem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Full wiring of adapter-ecc, with the real Flyway migrations on a real MySQL. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderAdapterApplicationTests {

    @Autowired
    private ErpProperties erpProperties;

    @Autowired
    private ErpSourceAdapter erpSourceAdapter;

    @Autowired
    private UomMappingService uomMappingService;

    @Test
    void contextLoads_withEccAdapterAndTimeouts() {
        assertThat(erpSourceAdapter.system()).isEqualTo(ErpSystem.ECC);
        assertThat(erpProperties.timeouts().read()).isEqualTo(Duration.ofSeconds(2));
    }

    @Test
    void readsUnitsFromTheMigratedTable() {
        assertThat(uomMappingService.toCanonical(ErpSystem.ECC, "VRKME", "CT")).isEqualTo("CT");
        assertThat(uomMappingService.toCanonical(ErpSystem.S4, "RequestedQuantityUnit", "ST")).isEqualTo("EA");
    }

    @Test
    void cartonUnitIsNotMappedForS4_onPurpose() {
        assertThatThrownBy(() -> uomMappingService.toCanonical(ErpSystem.S4, "RequestedQuantityUnit", "KAR"))
                .isInstanceOf(UnmappableOrderException.class);
    }
}

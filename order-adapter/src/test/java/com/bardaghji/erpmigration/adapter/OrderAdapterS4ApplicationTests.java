package com.bardaghji.erpmigration.adapter;

import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.contract.ErpSystem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/** Same application, started as adapter-s4: only the S/4 beans must exist. */
@SpringBootTest(properties = "adapter.erp-system=S4")
@Import(TestcontainersConfiguration.class)
class OrderAdapterS4ApplicationTests {

    @Autowired
    private ErpSourceAdapter erpSourceAdapter;   // fails if there are zero or two adapters

    @Test
    void contextLoads_withS4Adapter() {
        assertThat(erpSourceAdapter.system()).isEqualTo(ErpSystem.S4);
    }
}

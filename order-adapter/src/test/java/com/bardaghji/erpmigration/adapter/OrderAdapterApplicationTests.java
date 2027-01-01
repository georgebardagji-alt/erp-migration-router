package com.bardaghji.erpmigration.adapter;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.contract.ErpSystem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** The only test that proves the full wiring. Business rules are tested without Spring. */
@SpringBootTest
class OrderAdapterApplicationTests {

    @Autowired
    private ErpProperties erpProperties;

    @Autowired
    private ErpSourceAdapter erpSourceAdapter;

    @Test
    void contextLoads_withEccAdapterAndTimeouts() {
        assertThat(erpSourceAdapter.system()).isEqualTo(ErpSystem.ECC);
        assertThat(erpProperties.timeouts().read()).isEqualTo(Duration.ofSeconds(2));
    }
}

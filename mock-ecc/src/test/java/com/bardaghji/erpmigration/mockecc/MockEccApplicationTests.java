package com.bardaghji.erpmigration.mockecc;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;


@WebMvcTest
class MockEccApplicationTests {
    private final EccSampleOrderFactory eccSampleOrderFactory = new EccSampleOrderFactory();
    @Test
    void order4500123_hasOneLineAndStatusA() {
        Map<String, Object> order = eccSampleOrderFactory.Create(4500123L);

        assertThat(order.get("VBELN")).isEqualTo("0004500123");
        assertThat(order.get("KUNNR")).isEqualTo("0000100123");
        assertThat(order.get("AUDAT")).isEqualTo("20260920");
        assertThat(order.get("GBSTK")).isEqualTo("A");
        assertThat(order.get("NETWR")).isEqualTo("50.00");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) order.get("ITEMS");
        assertThat(items).hasSize(1);
        assertThat(items.get(0))
                .containsEntry("POSNR", "000010")
                .containsEntry("MATNR", "MAT-001")
                .containsEntry("KWMENG", "2.000")
                .containsEntry("VRKME", "EA");
    }
}

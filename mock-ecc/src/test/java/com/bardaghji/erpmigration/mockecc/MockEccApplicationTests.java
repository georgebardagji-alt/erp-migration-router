package com.bardaghji.erpmigration.mockecc;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;
@Import(EccSampleOrderFactory.class)

@WebMvcTest
class MockEccApplicationTests {
    private final EccSampleOrderFactory eccSampleOrderFactory = new EccSampleOrderFactory();
    @Autowired
    MockMvc mockMvc;
    @Test
    void order4500123_hasOneLineAndStatusA() {
        Map<String, Object> order = eccSampleOrderFactory.create(4500123L);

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

    @Test
    void order4500124_hasTwoLineAndStatusB() {
        Map<String, Object> order = eccSampleOrderFactory.create(4500124);

        assertThat(order.get("VBELN")).isEqualTo("0004500124");
        assertThat(order.get("KUNNR")).isEqualTo("0000100124");
        assertThat(order.get("AUDAT")).isEqualTo("20260921");
        assertThat(order.get("GBSTK")).isEqualTo("B");
        assertThat(order.get("NETWR")).isEqualTo("125.00");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) order.get("ITEMS");
        assertThat(items).hasSize(2);
        assertThat(items.get(0))
                .containsEntry("POSNR", "000010")
                .containsEntry("MATNR", "MAT-001")
                .containsEntry("KWMENG", "2.000")
                .containsEntry("VRKME", "EA");
        assertThat(items.get(1))
                .containsEntry("POSNR", "000020")
                .containsEntry("MATNR", "MAT-002")
                .containsEntry("KWMENG", "3.000")
                .containsEntry("VRKME", "EA");

    }

    @Test
    void order4500125_hasThreeLineAndStatusC() {
        Map<String, Object> order = eccSampleOrderFactory.create(4500125);

        assertThat(order.get("VBELN")).isEqualTo("0004500125");
        assertThat(order.get("KUNNR")).isEqualTo("0000100125");
        assertThat(order.get("AUDAT")).isEqualTo("20260922");
        assertThat(order.get("GBSTK")).isEqualTo("C");
        assertThat(order.get("NETWR")).isEqualTo("225.00");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) order.get("ITEMS");
        assertThat(items).hasSize(3);
        assertThat(items.get(0))
                .containsEntry("POSNR", "000010")
                .containsEntry("MATNR", "MAT-001")
                .containsEntry("KWMENG", "2.000")
                .containsEntry("VRKME", "EA");
        assertThat(items.get(1))
                .containsEntry("POSNR", "000020")
                .containsEntry("MATNR", "MAT-002")
                .containsEntry("KWMENG", "3.000")
                .containsEntry("VRKME", "EA");
        assertThat(items.get(2))
                .containsEntry("POSNR", "000030")
                .containsEntry("MATNR", "MAT-003")
                .containsEntry("KWMENG", "4.000")
                .containsEntry("VRKME", "EA");

    }

    @Test
    void order4500129_hasThreeLineAndStatusA() {
        Map<String, Object> order = eccSampleOrderFactory.create(4500129);

        assertThat(order.get("VBELN")).isEqualTo("0004500129");
        assertThat(order.get("KUNNR")).isEqualTo("0000100129");
        assertThat(order.get("AUDAT")).isEqualTo("20260926");
        assertThat(order.get("GBSTK")).isEqualTo("A");
        assertThat(order.get("NETWR")).isEqualTo("50.00");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) order.get("ITEMS");
        assertThat(items).hasSize(1);
        assertThat(items.get(0))
                .containsEntry("POSNR", "000010")
                .containsEntry("MATNR", "MAT-001")
                .containsEntry("KWMENG", "2.000")
                .containsEntry("VRKME", "CT");

    }

    @Test
    void return404WhenNormalizedStartWith99 () throws Exception {
        mockMvc.perform(get("/sap/ecc/salesorders/99000001")).andExpect(status().isNotFound());
        mockMvc.perform(get("/sap/ecc/salesorders/0099000001")).andExpect(status().isNotFound());
    }

    @Test
    void return200WithNormalizedPayloadForNormalId () throws Exception {
        mockMvc.perform(get("/sap/ecc/salesorders/4500123")).
                andExpect(status().isOk()).
                andExpect(jsonPath("$.VBELN").value("0004500123")).
                andExpect(jsonPath("$.ITEMS.length()").value(1));
    }

    @Test
    void return400WithWrongPayload () throws Exception {
        mockMvc.perform(get("/sap/ecc/salesorders/123abc")).
                andExpect(status().isBadRequest());
        mockMvc.perform(get("/sap/ecc/salesorders/+123")).
                andExpect(status().isBadRequest());
        mockMvc.perform(get("/sap/ecc/salesorders/1234567891234")).
                andExpect(status().isBadRequest());
        mockMvc.perform(get("/sap/ecc/salesorders/-5")).
                andExpect(status().isBadRequest());
    }
}

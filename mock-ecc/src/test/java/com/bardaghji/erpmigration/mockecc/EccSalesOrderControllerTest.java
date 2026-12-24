package com.bardaghji.erpmigration.mockecc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EccSalesOrderController.class)
@Import(EccSampleOrderFactory.class)
class EccSalesOrderControllerTest {

    private static final String URL = "/sap/ecc/salesorders/{vbeln}";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"4500123", "0004500123"})
    void validId_returnsEccJson(String vbeln) throws Exception {
        mockMvc.perform(get(URL, vbeln))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.VBELN").value("0004500123"))
                .andExpect(jsonPath("$.KUNNR").value("0000100123"))
                .andExpect(jsonPath("$.AUDAT").value("20260920"))
                .andExpect(jsonPath("$.NETWR").value("50.00"))
                .andExpect(jsonPath("$.WAERK").value("EUR"))
                .andExpect(jsonPath("$.GBSTK").value("A"))
                .andExpect(jsonPath("$.ITEMS.length()").value(1))
                .andExpect(jsonPath("$.ITEMS[0].POSNR").value("000010"))
                .andExpect(jsonPath("$.ITEMS[0].MATNR").value("MAT-001"))
                .andExpect(jsonPath("$.ITEMS[0].KWMENG").value("2.000"))
                .andExpect(jsonPath("$.ITEMS[0].VRKME").value("EA"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99", "99000001", "0099000001"})
    void idStartingWith99_returns404(String vbeln) throws Exception {
        mockMvc.perform(get(URL, vbeln))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123abc", "+123", "-5", "12345678901"})
    void malformedId_returns400(String vbeln) throws Exception {
        mockMvc.perform(get(URL, vbeln))
                .andExpect(status().isBadRequest());
    }
}

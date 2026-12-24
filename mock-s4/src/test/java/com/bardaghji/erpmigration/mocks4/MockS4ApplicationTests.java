package com.bardaghji.erpmigration.mocks4;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static java.util.Map.entry;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

@Import(S4SampleOrderFactory.class)
@WebMvcTest
class MockS4ApplicationTests {
    private final S4SampleOrderFactory s4SampleOrderFactory = new S4SampleOrderFactory();
    @Autowired
    MockMvc mockMvc;
    private static final String BASE_PATH =
            "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('{id}')";

    @Test
    void contextLoads() {
    }

    @Test
    void order4500123_hasOneLineAndStatusA_inODataFormat() {
        Map<String, Object> response = s4SampleOrderFactory.create(4500123L);

        // OData v2 envelope: everything is wrapped in "d"
        assertThat(response).containsOnlyKeys("d");
        Map<String, Object> d = asMap(response.get("d"));

        // Header: no leading zeros, OData date, A/B/C status
        assertThat(d)
                .containsEntry("SalesOrder", "4500123")
                .containsEntry("SoldToParty", "100123")
                .containsEntry("SalesOrderDate", "/Date(1789862400000)/")
                .containsEntry("TotalNetAmount", "50.00")
                .containsEntry("TransactionCurrency", "EUR")
                .containsEntry("OverallSDProcessStatus", "A");

        // Items: d -> to_Item -> results
        List<Map<String, Object>> items = asList(asMap(d.get("to_Item")).get("results"));
        assertThat(items).hasSize(1);
        assertThat(items.get(0)).containsOnly(
                entry("SalesOrderItem", "10"),
                entry("Material", "MAT-001"),
                entry("RequestedQuantity", "2"),
                entry("RequestedQuantityUnit", "ST"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asList(Object value) {
        assertThat(value).isInstanceOf(List.class);
        return (List<Map<String, Object>>) value;
    }

    @Test
    void testMockAPICall() throws Exception{
        mockMvc.perform(get("/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('4500123')"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.SalesOrder").value("4500123"))
                .andExpect(jsonPath("$.d.SalesOrderDate").value("/Date(1789862400000)/"))
                .andExpect(jsonPath("$.d.to_Item.results.length()").value(1))
                .andExpect(jsonPath("$.d.to_Item.results[0].RequestedQuantity").value("2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99000001", "0099000001"})
    void returns404ForIdsStartingWith99IncludingLeadingZeros(String id) throws Exception {
        mockMvc.perform(get(BASE_PATH, id))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "12345678901", "-5", "+123"})
    void returns400ForUnsupportedPayload(String id) throws Exception {
        mockMvc.perform(get(BASE_PATH, id))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"%274500123%"})
    void returns200ForDifferentEncoding(String id) throws Exception {
        mockMvc.perform(get(BASE_PATH, id))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"4500127"})
    void returnsExpectedTotalAmount12500(String id) throws Exception {
        mockMvc.perform(get(BASE_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.TotalNetAmount").value(125.00));
    }

    @ParameterizedTest
    @ValueSource(strings = {"4500127"})
    void returnsTotalPlusPoint1(String id) throws Exception {
        mockMvc.perform(get(BASE_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.TotalNetAmount").value(125.01));
    }
}

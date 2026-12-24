package com.bardaghji.erpmigration.mocks4;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web layer only: route, validation, status codes, $expand handling, JSON shape.
 * Detailed business values are covered by S4SampleOrderFactoryTest.
 * Scenarios use their default value (enabled = true).
 */
@WebMvcTest(S4SalesOrderController.class)
@Import(S4SampleOrderFactory.class)
@EnableConfigurationProperties(ScenarioProperties.class)
class S4SalesOrderControllerTest {

    private static final String ENTITY = "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder";
    private static final String BY_ID = ENTITY + "('{id}')";

    @Autowired
    MockMvc mockMvc;

    @Test
    void returns200_withExpandedOrder() throws Exception {
        mockMvc.perform(get(BY_ID, "4500123").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.SalesOrder").value("4500123"))
                .andExpect(jsonPath("$.d.SalesOrderDate").value("/Date(1789862400000)/"))
                .andExpect(jsonPath("$.d.TotalNetAmount").value("50.00"))
                .andExpect(jsonPath("$.d.to_Item.results.length()").value(1))
                .andExpect(jsonPath("$.d.to_Item.results[0].RequestedQuantity").value("2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99000001", "0099000001"})
    void returns404_whenIdStartsWith99_evenWithLeadingZeros(String id) throws Exception {
        mockMvc.perform(get(BY_ID, id))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "12345678901", "-5", "+123"})
    void returns400_whenIdIsNotOneToTenDigits(String id) throws Exception {
        mockMvc.perform(get(BY_ID, id))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns200_whenQuotesAreUrlEncoded() throws Exception {
        mockMvc.perform(get(URI.create(ENTITY + "(%274500123%27)")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.SalesOrder").value("4500123"));
    }

    // ---------------------------------------------------------------------------------
    // $expand
    // ---------------------------------------------------------------------------------

    @Test
    void withExpand_inlinesItems() throws Exception {
        mockMvc.perform(get(BY_ID, "4500123").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.to_Item.results.length()").value(1))
                .andExpect(jsonPath("$.d.to_Item.__deferred").doesNotExist());
    }

    @Test
    void withoutExpand_returnsDeferredLink() throws Exception {
        mockMvc.perform(get(BY_ID, "4500123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.to_Item.__deferred.uri")
                        .value("/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('4500123')/to_Item"))
                .andExpect(jsonPath("$.d.to_Item.results").doesNotExist());
    }

    @Test
    void unknownExpand_returns400() throws Exception {
        mockMvc.perform(get(BY_ID, "4500123").param("$expand", "to_Partner"))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------------------------
    // Scenarios reach the HTTP response (default: enabled)
    // ---------------------------------------------------------------------------------

    @Test
    void order4500127_hasTotalPlusOneCent() throws Exception {
        mockMvc.perform(get(BY_ID, "4500127").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.TotalNetAmount").value("125.01"));   // string, not double
    }

    @Test
    void order4500128_hasOneLineMissing() throws Exception {
        mockMvc.perform(get(BY_ID, "4500128").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.to_Item.results.length()").value(2))
                .andExpect(jsonPath("$.d.TotalNetAmount").value("225.00"));
    }
}
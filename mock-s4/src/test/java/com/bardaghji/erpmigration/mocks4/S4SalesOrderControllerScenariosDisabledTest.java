package com.bardaghji.erpmigration.mocks4;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Proves the configuration property mock.s4.scenarios.enabled=false travels
 * ScenarioProperties -> controller -> factory, and turns every discrepancy off.
 */
@WebMvcTest(controllers = S4SalesOrderController.class,
        properties = "mock.s4.scenarios.enabled=false")
@Import(S4SampleOrderFactory.class)
@EnableConfigurationProperties(ScenarioProperties.class)
class S4SalesOrderControllerScenariosDisabledTest {

    private static final String BY_ID = "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('{id}')";

    @Autowired
    MockMvc mockMvc;

    @Test
    void order4500127_hasNormalTotal() throws Exception {
        mockMvc.perform(get(BY_ID, "4500127").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.TotalNetAmount").value("125.00"));
    }

    @Test
    void order4500128_keepsAllThreeLines() throws Exception {
        mockMvc.perform(get(BY_ID, "4500128").param("$expand", "to_Item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.d.to_Item.results.length()").value(3));
    }
}
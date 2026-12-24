package com.bardaghji.erpmigration.mocks4;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
public class S4SalesOrderController {
    private final S4SampleOrderFactory s4SampleOrderFactory;
    private final ScenarioProperties scenarios;

    private static final Pattern VBELN_PATTERN = Pattern.compile("[0-9]{1,10}");
    private static final String ENTITY_PATH = "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder";

    public S4SalesOrderController(S4SampleOrderFactory s4SampleOrderFactory, ScenarioProperties scenarios){
        this.s4SampleOrderFactory = s4SampleOrderFactory;
        this.scenarios = scenarios;
    }
    @GetMapping(ENTITY_PATH + "('{id}')")
    public ResponseEntity<Map<String, Object>> getS4SalesOrder(@PathVariable String id, @RequestParam(name = "$expand", required = false) String expand){
        if (!VBELN_PATTERN.matcher(id).matches()) {
            return ResponseEntity.badRequest().build();
        }
        String normalized = id.replaceFirst("^0+", "");
        if (normalized.startsWith("99")) {
            return ResponseEntity.notFound().build();
        }
        if (expand != null && !expand.equals("to_Item")) {
            return ResponseEntity.badRequest().build();
        }
        Map<String, Object> response = s4SampleOrderFactory.create(Long.parseLong(id), scenarios.enabled());
        if (expand == null) {
            deferItems(response, id);
        }
        return ResponseEntity.ok(response);
    }

    @SuppressWarnings("unchecked")
    private static void deferItems(Map<String, Object> response, String id) {
        Map<String, Object> d = (Map<String, Object>) response.get("d");
        d.put("to_Item", Map.of("__deferred",
                Map.of("uri", ENTITY_PATH + "('" + id + "')/to_Item")));
    }
}

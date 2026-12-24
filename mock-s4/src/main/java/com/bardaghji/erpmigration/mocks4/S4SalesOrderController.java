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
    private static final Pattern VBELN_PATTERN = Pattern.compile("[0-9]{1,10}");
    private static final String ENTITY_PATH = "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder";

    public S4SalesOrderController(S4SampleOrderFactory s4SampleOrderFactory){
        this.s4SampleOrderFactory = s4SampleOrderFactory;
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
        return ResponseEntity.ok(s4SampleOrderFactory.create(Long.parseLong(id)));
    }
}

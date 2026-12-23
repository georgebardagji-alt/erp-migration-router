package com.bardaghji.erpmigration.mocks4;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
@RestController
public class S4SalesOrderController {
    private final S4SampleOrderFactory s4SampleOrderFactory;

    public S4SalesOrderController(S4SampleOrderFactory s4SampleOrderFactory){
        this.s4SampleOrderFactory = s4SampleOrderFactory;
    }
    @GetMapping("/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('{id}')")
    public ResponseEntity<Map<String, Object>> getS4SalesOrder(@PathVariable String id){
        return ResponseEntity.ok(s4SampleOrderFactory.create(Long.parseLong(id)));
    }
}

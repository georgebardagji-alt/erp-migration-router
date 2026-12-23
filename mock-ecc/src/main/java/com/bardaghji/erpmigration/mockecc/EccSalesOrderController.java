package com.bardaghji.erpmigration.mockecc;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Pattern;

@RestController
public class EccSalesOrderController {
    private final EccSampleOrderFactory eccSampleOrderFactory;
    private static final Pattern VBELN_PATTERN = Pattern.compile("[0-9]{1,10}");

    public EccSalesOrderController (EccSampleOrderFactory eccSampleOrderFactory){
        this.eccSampleOrderFactory = eccSampleOrderFactory;
    }
    @GetMapping("/sap/ecc/salesorders/{vbeln}")
    public ResponseEntity<Map<String, Object>> getSalesOrders (@PathVariable String vbeln) {
        if (vbeln == null || !VBELN_PATTERN.matcher(vbeln).matches()) {
            return ResponseEntity.badRequest().build();
        }
        String normalized = vbeln.replaceFirst("^0+", "");
        if (normalized.startsWith("99")) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(eccSampleOrderFactory.create(Long.parseLong(vbeln)));
    }
}

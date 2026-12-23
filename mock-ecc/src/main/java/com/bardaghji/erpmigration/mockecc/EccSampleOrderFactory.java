package com.bardaghji.erpmigration.mockecc;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
@Component
public class EccSampleOrderFactory {
    // This class will create Order samples based on a Long variable, it will construct a LinkedHashMap object.
    //Based on the Long entry, this will automate the Sample creation based on specific calculation.
    private static final LocalDate BASE_DATE = LocalDate.of(2026,9,1);
    private static final BigDecimal UNIT_PRICE = new BigDecimal("25.00");
    private static final String[] STATUSES = {"A", "B", "C"};

    public Map<String, Object> Create(Long n){
        if (n < 0){
            throw new IllegalArgumentException("Order must be >= O"+ n);
        }

        List<Map<String, Object>> items = new ArrayList<>(createLineCount(n));
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i <= createLineCount(n); i++){
            BigDecimal quantity = BigDecimal.valueOf(i+1);
            total = total.add(UNIT_PRICE.multiply(quantity));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("POSNR", String.format("%06d", 10 * i));
            item.put("MATNR", "MAT-" + String.format("%03d", i));
            item.put("KWMENG", quantity.setScale(3).toPlainString());
            item.put("VRKME", createUnitVRKME(n));
            items.add(item);
        }

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("VBELN", String.format("%010d", n));
        order.put("KUNNR", String.format("%010d", createCustomerKUNNR(n)));
        order.put("AUDAT", createOrderDateAUDAT(n));
        order.put("NETWR", total.toPlainString());
        order.put("WAERK", "EUR");
        order.put("GBSTK", createStatusGBSTK(n));
        order.put("ITEMS", items);
        return order;
    }

    private String createCustomerKUNNR (Long n){
        return String.format("%010d", 100000 + (n % 1000));
    }

    private String createOrderDateAUDAT (Long n){
        return BASE_DATE.plusDays(n % 28).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private String createStatusGBSTK (Long n){
        return STATUSES[(int) (n % 3)];
    }

    private int createLineCount (Long n){
        return 1 + (int) (n % 3);
    }

    private String createUnitVRKME (Long n){
        return (n % 10 == 9) ? "CT" : "EA";
    }

}

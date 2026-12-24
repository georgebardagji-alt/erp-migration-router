package com.bardaghji.erpmigration.mocks4;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
@Component
public class S4SampleOrderFactory {
    // This class will create Order samples based on a Long variable, it will construct a LinkedHashMap object.
    //Based on the Long entry, this will automate the Sample creation based on specific calculation.
    private static final LocalDate BASE_DATE = LocalDate.of(2026,9,1);
    private static final BigDecimal UNIT_PRICE = new BigDecimal("25.00");
    private static final String[] STATUSES = {"A", "B", "C"};

    public Map<String, Object> create(long n, boolean scenariosEnabled){
        if (n < 0){
            throw new IllegalArgumentException("Order must be >= 0"+ n);
        }

        List<Map<String, Object>> items = new ArrayList<>(createLineCount(n));
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 1; i <= createLineCount(n); i++){
            BigDecimal quantity = BigDecimal.valueOf(i+1);
            total = total.add(UNIT_PRICE.multiply(quantity));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("SalesOrderItem", String.valueOf(10 * i));
            item.put("Material", "MAT-" + String.format("%03d", i));
            item.put("RequestedQuantity", quantity.toPlainString());
            item.put("RequestedQuantityUnit", createUnitVRKME(n));
            items.add(item);
        }
        DiscrepancyScenario scenario = DiscrepancyScenario.forOrderId(n, createLineCount(n), scenariosEnabled);
        switch (scenario) {
            case WRONG_TOTAL -> total = total.add(new BigDecimal("0.01"));
            case MISSING_LINE -> items.removeLast();   // total intentionally unchanged
            case NONE -> { }
        }

        Map<String, Object> resultsWrapper = new LinkedHashMap<>();
        resultsWrapper.put("results", items);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("SalesOrder", String.valueOf(n));
        order.put("SoldToParty", createCustomerKUNNR(n));
        order.put("SalesOrderDate", createOrderDateAUDAT(n));
        order.put("TotalNetAmount", total.toPlainString());
        order.put("TransactionCurrency", "EUR");
        order.put("OverallSDProcessStatus", createStatusGBSTK(n));
        order.put("to_Item", resultsWrapper);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("d", order);

        return root;
    }

    private String createCustomerKUNNR (long n){
        return String.valueOf(100000 + (n % 1000));
    }

    private String createOrderDateAUDAT (long n){
        LocalDate orderDate = BASE_DATE.plusDays(Math.floorMod(n, 28));
        long epochMillis = orderDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        return "/Date(" + epochMillis + ")/";
    }

    private String createStatusGBSTK (long n){
        return STATUSES[(int) (n % 3)];
    }

    private int createLineCount (long n){
        return 1 + (int) (n % 3);
    }

    private String createUnitVRKME (long n){
        return (n % 10 == 9) ? "KAR" : "ST";
    }

}

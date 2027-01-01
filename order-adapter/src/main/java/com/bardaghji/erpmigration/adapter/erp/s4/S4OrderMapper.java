package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.mapping.SapFormats;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import com.bardaghji.erpmigration.contract.ErpSystem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Translates S/4 vocabulary to the canonical model. The only lookup is the cached units table. */
public class S4OrderMapper {

    // OData v2 date: /Date(<epoch milliseconds>)/
    private static final Pattern ODATA_DATE = Pattern.compile("/Date\\((-?[0-9]{1,15})\\)/");

    private final UomMappingService units;

    public S4OrderMapper(UomMappingService units) {
        this.units = units;
    }

    public CanonicalOrder toCanonical(S4SalesOrder source) {
        String orderId = SapFormats.stripLeadingZeros("SalesOrder", source.salesOrder());
        String customerId = SapFormats.stripLeadingZeros("SoldToParty", source.soldToParty());
        LocalDate orderDate = parseODataDate(source.salesOrderDate());
        BigDecimal totalAmount = SapFormats.parseDecimal("TotalNetAmount", source.totalNetAmount());
        String currency = SapFormats.required("TransactionCurrency", source.transactionCurrency());
        OrderStatus status = mapStatus(source.overallSDProcessStatus());
        List<CanonicalOrderItem> items = mapItems(source.toItem());

        try {
            return new CanonicalOrder(orderId, customerId, orderDate, totalAmount, currency, status, items);
        } catch (IllegalArgumentException ex) {
            throw UnmappableOrderException.forField("to_Item", ex.getMessage(), ex);
        }
    }

    private List<CanonicalOrderItem> mapItems(S4ItemCollection collection) {
        List<S4SalesOrderItem> items = collection == null ? null : collection.results();
        if (items == null || items.isEmpty() || items.stream().anyMatch(Objects::isNull)) {
            throw UnmappableOrderException.forField("to_Item", String.valueOf(items), null);
        }
        return items.stream().map(this::mapItem).toList();
    }

    private CanonicalOrderItem mapItem(S4SalesOrderItem item) {
        int lineNumber = SapFormats.parseLineNumber("SalesOrderItem", item.salesOrderItem());
        String sku = SapFormats.required("Material", item.material());
        BigDecimal quantity = SapFormats.parseDecimal("RequestedQuantity", item.requestedQuantity());
        String unit = units.toCanonical(ErpSystem.S4, "RequestedQuantityUnit", item.requestedQuantityUnit());

        try {
            return new CanonicalOrderItem(lineNumber, sku, quantity, unit);
        } catch (IllegalArgumentException ex) {
            throw UnmappableOrderException.forField("to_Item", ex.getMessage(), ex);
        }
    }

    private OrderStatus mapStatus(String status) {
        return switch (SapFormats.required("OverallSDProcessStatus", status)) {
            case "A" -> OrderStatus.OPEN;
            case "B" -> OrderStatus.IN_PROGRESS;
            case "C" -> OrderStatus.COMPLETED;
            default -> throw UnmappableOrderException.forField("OverallSDProcessStatus", status, null);
        };
    }

    private LocalDate parseODataDate(String value) {
        Matcher matcher = ODATA_DATE.matcher(SapFormats.required("SalesOrderDate", value));
        if (!matcher.matches()) {
            throw UnmappableOrderException.forField("SalesOrderDate", value, null);
        }
        // UTC, never the server's time zone: otherwise the order date could move by one day
        return LocalDate.ofInstant(Instant.ofEpochMilli(Long.parseLong(matcher.group(1))), ZoneOffset.UTC);
    }
}

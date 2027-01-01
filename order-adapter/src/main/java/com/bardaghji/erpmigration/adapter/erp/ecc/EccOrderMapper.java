package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.mapping.SapFormats;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import com.bardaghji.erpmigration.contract.ErpSystem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Translates ECC vocabulary to the canonical model. The only lookup is the cached units table. */
public class EccOrderMapper {

    private final UomMappingService units;

    public EccOrderMapper(UomMappingService units) {
        this.units = units;
    }

    public CanonicalOrder toCanonical(EccSalesOrder source) {
        String orderId = SapFormats.stripLeadingZeros("VBELN", source.vbeln());
        String customerId = SapFormats.stripLeadingZeros("KUNNR", source.kunnr());
        LocalDate orderDate = SapFormats.parseSapDate("AUDAT", source.audat());
        BigDecimal totalAmount = SapFormats.parseDecimal("NETWR", source.netwr());
        String currency = SapFormats.required("WAERK", source.waerk());
        OrderStatus status = mapStatus(source.gbstk());
        List<CanonicalOrderItem> items = mapItems(source.items());

        try {
            return new CanonicalOrder(orderId, customerId, orderDate, totalAmount, currency, status, items);
        } catch (IllegalArgumentException ex) {
            throw UnmappableOrderException.forField("ITEMS", ex.getMessage(), ex);
        }
    }

    private List<CanonicalOrderItem> mapItems(List<EccSalesOrderItem> items) {
        if (items == null || items.isEmpty() || items.stream().anyMatch(Objects::isNull)) {
            throw UnmappableOrderException.forField("ITEMS", String.valueOf(items), null);
        }
        return items.stream().map(this::mapItem).toList();
    }

    private CanonicalOrderItem mapItem(EccSalesOrderItem item) {
        int lineNumber = SapFormats.parseLineNumber("POSNR", item.posnr());
        String sku = SapFormats.required("MATNR", item.matnr());
        BigDecimal quantity = SapFormats.parseDecimal("KWMENG", item.kwmeng());
        String unit = units.toCanonical(ErpSystem.ECC, "VRKME", item.vrkme());

        try {
            return new CanonicalOrderItem(lineNumber, sku, quantity, unit);
        } catch (IllegalArgumentException ex) {
            throw UnmappableOrderException.forField("ITEMS", ex.getMessage(), ex);
        }
    }

    private OrderStatus mapStatus(String gbstk) {
        return switch (SapFormats.required("GBSTK", gbstk)) {
            case "A" -> OrderStatus.OPEN;
            case "B" -> OrderStatus.IN_PROGRESS;
            case "C" -> OrderStatus.COMPLETED;
            default -> throw UnmappableOrderException.forField("GBSTK", gbstk, null);
        };
    }
}

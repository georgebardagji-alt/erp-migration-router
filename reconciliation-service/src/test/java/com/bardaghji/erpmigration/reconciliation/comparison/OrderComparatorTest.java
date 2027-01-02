package com.bardaghji.erpmigration.reconciliation.comparison;

import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderComparatorTest {

    private final OrderComparator comparator = new OrderComparator();

    @Test
    void identicalOrders_haveNoDifference() {
        assertThat(comparator.compare(order("50.00", item(10, "2", "EA")), order("50.00", item(10, "2", "EA")))).isEmpty();
    }

    @Test
    void oneCentIsADifference() {
        assertThat(comparator.compare(order("50.00", item(10, "2", "EA")), order("50.01", item(10, "2", "EA"))))
                .containsExactly(new FieldDiff("totalAmount", "totalAmount", DiscrepancyType.VALUE_DIFF, "50.00", "50.01"));
    }

    @Test
    void trailingZerosAreNotADifference() {
        assertThat(comparator.compare(order("50.00", item(10, "2.000", "EA")), order("50", item(10, "2", "EA")))).isEmpty();
    }

    @Test
    void everyHeaderFieldIsCompared() {
        List<CanonicalOrderItem> items = List.of(item(10, "2", "EA"));
        CanonicalOrder ecc = new CanonicalOrder("1", "100", LocalDate.of(2026, 9, 20), BigDecimal.ONE, "EUR",
                OrderStatus.OPEN, items);
        CanonicalOrder s4 = new CanonicalOrder("2", "200", LocalDate.of(2026, 9, 19), BigDecimal.TWO, "USD",
                OrderStatus.COMPLETED, items);

        assertThat(comparator.compare(ecc, s4)).extracting(FieldDiff::fieldName)
                .containsExactly("orderId", "customerId", "orderDate", "totalAmount", "currency", "status");
    }

    @Test
    void aMissingLineIsReportedOnce_andDoesNotShiftTheNextOnes() {
        CanonicalOrder ecc = order("50.00", item(10, "2", "EA"), item(20, "3", "EA"), item(30, "4", "EA"));
        CanonicalOrder s4 = order("50.00", item(10, "2", "EA"), item(30, "4", "EA"));

        assertThat(comparator.compare(ecc, s4)).containsExactly(
                new FieldDiff("items[]", "items[20]", DiscrepancyType.MISSING_IN_S4, "MAT-20 3 EA", null));
        assertThat(comparator.compare(s4, ecc)).containsExactly(
                new FieldDiff("items[]", "items[20]", DiscrepancyType.MISSING_IN_ECC, null, "MAT-20 3 EA"));
    }

    @Test
    void differencesOnALine_giveTheKindOfFieldAndTheExactPlace() {
        CanonicalOrder ecc = order("50.00", item(10, "2", "EA"), item(20, "3", "CT"));
        CanonicalOrder s4 = order("50.00", item(10, "2", "EA"), new CanonicalOrderItem(20, "OTHER", new BigDecimal("4"), "EA"));

        assertThat(comparator.compare(ecc, s4)).containsExactly(
                new FieldDiff("items[].sku", "items[20].sku", DiscrepancyType.VALUE_DIFF, "MAT-20", "OTHER"),
                new FieldDiff("items[].quantity", "items[20].quantity", DiscrepancyType.VALUE_DIFF, "3", "4"),
                new FieldDiff("items[].unit", "items[20].unit", DiscrepancyType.VALUE_DIFF, "CT", "EA"));
    }

    private static CanonicalOrder order(String total, CanonicalOrderItem... items) {
        return new CanonicalOrder("4500123", "100123", LocalDate.of(2026, 9, 20), new BigDecimal(total), "EUR",
                OrderStatus.OPEN, List.of(items));
    }

    private static CanonicalOrderItem item(int line, String quantity, String unit) {
        return new CanonicalOrderItem(line, "MAT-" + line, new BigDecimal(quantity), unit);
    }
}

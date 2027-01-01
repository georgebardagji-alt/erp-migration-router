package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.mapping.UomTestData;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Expected values are hand-computed literals (reference table in the project status file). */
class EccOrderMapperTest {

    private static final EccSalesOrderItem LINE_10 = new EccSalesOrderItem("000010", "MAT-001", "2.000", "EA");
    private static final EccSalesOrderItem LINE_20 = new EccSalesOrderItem("000020", "MAT-002", "3.000", "EA");

    private final EccOrderMapper mapper = new EccOrderMapper(UomTestData.units());

    private static EccSalesOrder order(String audat, String gbstk, List<EccSalesOrderItem> items) {
        return new EccSalesOrder("0004500123", "0000100123", audat, "50.00", "EUR", gbstk, items);
    }

    @Test
    void mapsEveryFieldOfAOneLineOrder() {
        CanonicalOrder result = mapper.toCanonical(order("20260920", "A", List.of(LINE_10)));

        assertThat(result.orderId()).isEqualTo("4500123");
        assertThat(result.customerId()).isEqualTo("100123");
        assertThat(result.orderDate()).isEqualTo(LocalDate.of(2026, 9, 20));
        assertThat(result.totalAmount()).isEqualByComparingTo("50");
        assertThat(result.currency()).isEqualTo("EUR");
        assertThat(result.status()).isEqualTo(OrderStatus.OPEN);
        assertThat(result.items()).hasSize(1);
        CanonicalOrderItem line = result.items().getFirst();
        assertThat(line.lineNumber()).isEqualTo(10);
        assertThat(line.sku()).isEqualTo("MAT-001");
        assertThat(line.quantity()).isEqualByComparingTo("2");
        assertThat(line.unit()).isEqualTo("EA");
    }

    @Test
    void mapsEveryLine() {
        CanonicalOrder result = mapper.toCanonical(order("20260921", "B", List.of(LINE_10, LINE_20)));

        assertThat(result.status()).isEqualTo(OrderStatus.IN_PROGRESS);
        assertThat(result.items()).extracting(CanonicalOrderItem::lineNumber).containsExactly(10, 20);
        assertThat(result.items()).extracting(CanonicalOrderItem::sku).containsExactly("MAT-001", "MAT-002");
    }

    @Test
    void mapsStatusC() {
        assertThat(mapper.toCanonical(order("20260922", "C", List.of(LINE_10))).status()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void mapsCartonUnit() {
        var carton = new EccSalesOrderItem("000010", "MAT-001", "2.000", "CT");

        assertThat(mapper.toCanonical(order("20260926", "A", List.of(carton))).items().getFirst().unit()).isEqualTo("CT");
    }

    @Test
    void rejectsUnknownStatus() {
        assertUnmappable(order("20260920", "X", List.of(LINE_10)), "GBSTK", "X");
    }

    @Test
    void rejectsImpossibleDate() {
        assertUnmappable(order("20260230", "A", List.of(LINE_10)), "AUDAT", "20260230");
    }

    @Test
    void rejectsUnknownUnit() {
        var item = new EccSalesOrderItem("000010", "MAT-001", "2.000", "XXX");

        assertUnmappable(order("20260920", "A", List.of(item)), "VRKME", "XXX");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsOrderWithoutLines(List<EccSalesOrderItem> items) {
        assertUnmappable(order("20260920", "A", items), "ITEMS", "");
    }

    @Test
    void rejectsANullLine() {
        assertUnmappable(order("20260920", "A", Arrays.asList(LINE_10, null)), "ITEMS", "");
    }

    @Test
    void rejectsDuplicateLineNumber() {
        assertUnmappable(order("20260920", "A", List.of(LINE_10, LINE_10)), "ITEMS", "duplicate lineNumber 10");
    }

    @Test
    void rejectsZeroQuantity() {
        var item = new EccSalesOrderItem("000010", "MAT-001", "0.000", "EA");

        assertUnmappable(order("20260920", "A", List.of(item)), "ITEMS", "quantity must be > 0");
    }

    private void assertUnmappable(EccSalesOrder source, String field, String detail) {
        assertThatThrownBy(() -> mapper.toCanonical(source))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining(field)
                .hasMessageContaining(detail);
    }
}

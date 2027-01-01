package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.mapping.UomTestData;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Expected values are hand-computed literals (reference table in the project status file). */
class S4OrderMapperTest {

    private static final String DATE_2026_09_20 = "/Date(1789862400000)/";
    private static final S4SalesOrderItem LINE_10 = new S4SalesOrderItem("10", "MAT-001", "2", "ST");

    private final S4OrderMapper mapper = new S4OrderMapper(UomTestData.units());

    private static S4SalesOrder order(String date, String status, List<S4SalesOrderItem> items) {
        return new S4SalesOrder("4500123", "100123", date, "50.00", "EUR", status, new S4ItemCollection(items));
    }

    @Test
    void mapsEveryFieldOfAOneLineOrder() {
        CanonicalOrder result = mapper.toCanonical(order(DATE_2026_09_20, "A", List.of(LINE_10)));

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
        assertThat(line.unit()).isEqualTo("EA");   // ST in S/4
    }

    @ParameterizedTest
    @CsvSource({"B,IN_PROGRESS", "C,COMPLETED"})
    void mapsOtherStatuses(String status, OrderStatus expected) {
        assertThat(mapper.toCanonical(order(DATE_2026_09_20, status, List.of(LINE_10))).status()).isEqualTo(expected);
    }

    @Test
    void rejectsUnknownStatus() {
        assertUnmappable(order(DATE_2026_09_20, "X", List.of(LINE_10)), "OverallSDProcessStatus", "X");
    }

    @ParameterizedTest
    @ValueSource(strings = {"20260920", "/Date(abc)/", "/Date(1789862400000+0060)/"})
    void rejectsOtherDateFormats(String date) {
        assertUnmappable(order(date, "A", List.of(LINE_10)), "SalesOrderDate", date);
    }

    @Test
    void rejectsUnitMissingFromTheTable() {
        var carton = new S4SalesOrderItem("10", "MAT-001", "2", "KAR");

        assertUnmappable(order(DATE_2026_09_20, "A", List.of(carton)), "RequestedQuantityUnit", "KAR");
    }

    @ParameterizedTest
    @NullAndEmptySource   // null results = the lines were not expanded
    void rejectsOrderWithoutLines(List<S4SalesOrderItem> items) {
        assertUnmappable(order(DATE_2026_09_20, "A", items), "to_Item", "");
    }

    @Test
    void rejectsDuplicateLineNumber() {
        assertUnmappable(order(DATE_2026_09_20, "A", List.of(LINE_10, LINE_10)), "to_Item", "duplicate lineNumber 10");
    }

    private void assertUnmappable(S4SalesOrder source, String field, String detail) {
        assertThatThrownBy(() -> mapper.toCanonical(source))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining(field)
                .hasMessageContaining(detail);
    }
}

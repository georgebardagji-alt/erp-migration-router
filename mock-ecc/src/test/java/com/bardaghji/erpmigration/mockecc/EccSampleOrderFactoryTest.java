package com.bardaghji.erpmigration.mockecc;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Expected values are computed by hand from the sample-data recipe, never by running the factory. */
class EccSampleOrderFactoryTest {

    private final EccSampleOrderFactory factory = new EccSampleOrderFactory();

    @Test
    void order4500123_hasOneLineAndStatusA() {
        Map<String, Object> order = factory.create(4500123L);

        assertHeader(order, "0004500123", "0000100123", "20260920", "A", "50.00");
        assertThat(itemsOf(order)).containsExactly(
                item("000010", "MAT-001", "2.000", "EA"));
    }

    @Test
    void order4500124_hasTwoLinesAndStatusB() {
        Map<String, Object> order = factory.create(4500124L);

        assertHeader(order, "0004500124", "0000100124", "20260921", "B", "125.00");
        assertThat(itemsOf(order)).containsExactly(
                item("000010", "MAT-001", "2.000", "EA"),
                item("000020", "MAT-002", "3.000", "EA"));
    }

    @Test
    void order4500125_hasThreeLinesAndStatusC() {
        Map<String, Object> order = factory.create(4500125L);

        assertHeader(order, "0004500125", "0000100125", "20260922", "C", "225.00");
        assertThat(itemsOf(order)).containsExactly(
                item("000010", "MAT-001", "2.000", "EA"),
                item("000020", "MAT-002", "3.000", "EA"),
                item("000030", "MAT-003", "4.000", "EA"));
    }

    @Test
    void order4500129_endsWith9_usesCartons() {
        Map<String, Object> order = factory.create(4500129L);

        assertHeader(order, "0004500129", "0000100129", "20260926", "A", "50.00");
        assertThat(itemsOf(order)).containsExactly(
                item("000010", "MAT-001", "2.000", "CT"));
    }

    @Test
    void order4500119_endsWith9_usesCartonsOnEveryLine() {
        Map<String, Object> order = factory.create(4500119L);

        assertHeader(order, "0004500119", "0000100119", "20260916", "C", "225.00");
        assertThat(itemsOf(order)).containsExactly(
                item("000010", "MAT-001", "2.000", "CT"),
                item("000020", "MAT-002", "3.000", "CT"),
                item("000030", "MAT-003", "4.000", "CT"));
    }

    @Test
    void orderZero_isTheLowestValidId() {
        Map<String, Object> order = factory.create(0L);

        assertHeader(order, "0000000000", "0000100000", "20260901", "A", "50.00");
    }

    @Test
    void tenDigitId_exceedsIntRangeAndIsNotPadded() {
        Map<String, Object> order = factory.create(4500123000L);

        assertHeader(order, "4500123000", "0000100000", "20260917", "A", "50.00");
    }

    @Test
    void negativeId_isRejected() {
        assertThatThrownBy(() -> factory.create(-1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("order id must be >= 0: -1");
    }

    private static void assertHeader(Map<String, Object> order, String vbeln, String kunnr,
                                     String audat, String gbstk, String netwr) {
        assertThat(order)
                .containsEntry("VBELN", vbeln)
                .containsEntry("KUNNR", kunnr)
                .containsEntry("AUDAT", audat)
                .containsEntry("GBSTK", gbstk)
                .containsEntry("NETWR", netwr)
                .containsEntry("WAERK", "EUR");
    }

    private static Map<String, Object> item(String posnr, String matnr, String kwmeng, String vrkme) {
        return Map.of("POSNR", posnr, "MATNR", matnr, "KWMENG", kwmeng, "VRKME", vrkme);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> itemsOf(Map<String, Object> order) {
        return (List<Map<String, Object>>) order.get("ITEMS");
    }
}

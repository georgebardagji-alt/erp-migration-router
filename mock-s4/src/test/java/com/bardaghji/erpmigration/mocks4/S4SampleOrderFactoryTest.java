package com.bardaghji.erpmigration.mocks4;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/**
 * Plain unit tests, no Spring. Expected values are computed BY HAND from the recipe
 * (development plan §2.1) and written as literals: never recomputed with the same formulas.
 * Date reference: 2026-09-12 = 1789171200000 ms (architecture §9), 1 day = 86400000 ms.
 */
class S4SampleOrderFactoryTest {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("25.00");

    private final S4SampleOrderFactory factory = new S4SampleOrderFactory();

    // ---------------------------------------------------------------------------------
    // Normal order (no scenario)
    // ---------------------------------------------------------------------------------

    @Test
    void order4500123_hasOneLineAndStatusA_inODataFormat() {
        Map<String, Object> response = factory.create(4500123L, true);

        assertThat(response).containsOnlyKeys("d");
        assertThat(header(response))
                .containsEntry("SalesOrder", "4500123")
                .containsEntry("SoldToParty", "100123")
                .containsEntry("SalesOrderDate", "/Date(1789862400000)/")
                .containsEntry("TotalNetAmount", "50.00")
                .containsEntry("TransactionCurrency", "EUR")
                .containsEntry("OverallSDProcessStatus", "A");

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(1);
        assertThat(items.get(0)).containsOnly(
                entry("SalesOrderItem", "10"),
                entry("Material", "MAT-001"),
                entry("RequestedQuantity", "2"),
                entry("RequestedQuantityUnit", "ST"));
    }

    // ---------------------------------------------------------------------------------
    // Scenario 7: WRONG_TOTAL
    // ---------------------------------------------------------------------------------

    @Test
    void order4500127_scenarioEnabled_hasTotalPlusOneCent_andLinesUnchanged() {
        Map<String, Object> response = factory.create(4500127L, true);

        assertThat(header(response))
                .containsEntry("SalesOrder", "4500127")
                .containsEntry("SoldToParty", "100127")
                .containsEntry("SalesOrderDate", "/Date(1790208000000)/")
                .containsEntry("TotalNetAmount", "125.01")
                .containsEntry("OverallSDProcessStatus", "B");

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(2);
        assertThat(items.get(0)).containsEntry("SalesOrderItem", "10").containsEntry("RequestedQuantity", "2");
        assertThat(items.get(1)).containsEntry("SalesOrderItem", "20").containsEntry("RequestedQuantity", "3");
    }

    @Test
    void order4500127_scenarioDisabled_hasNormalTotal() {
        Map<String, Object> response = factory.create(4500127L, false);

        assertThat(header(response)).containsEntry("TotalNetAmount", "125.00");
        assertThat(items(response)).hasSize(2);
    }

    // ---------------------------------------------------------------------------------
    // Scenario 8: MISSING_LINE (only when the order has 2+ lines)
    // ---------------------------------------------------------------------------------

    @Test
    void order4500128_scenarioEnabled_dropsLastLine_totalUnchanged() {
        Map<String, Object> response = factory.create(4500128L, true);

        assertThat(header(response))
                .containsEntry("SoldToParty", "100128")
                .containsEntry("SalesOrderDate", "/Date(1790294400000)/")
                .containsEntry("OverallSDProcessStatus", "C")
                .containsEntry("TotalNetAmount", "225.00");   // total of the 3 original lines

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(2);
        assertThat(items).extracting(item -> item.get("SalesOrderItem")).containsExactly("10", "20");
    }

    @Test
    void order4500128_scenarioDisabled_keepsThreeLines() {
        Map<String, Object> response = factory.create(4500128L, false);

        assertThat(header(response)).containsEntry("TotalNetAmount", "225.00");

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(3);
        assertThat(items.get(2)).containsOnly(
                entry("SalesOrderItem", "30"),
                entry("Material", "MAT-003"),
                entry("RequestedQuantity", "4"),
                entry("RequestedQuantityUnit", "ST"));
    }

    @Test
    void order4500118_scenarioEnabled_twoLinesBecomeOne() {
        Map<String, Object> response = factory.create(4500118L, true);

        assertThat(header(response))
                .containsEntry("SoldToParty", "100118")
                .containsEntry("SalesOrderDate", "/Date(1789430400000)/")
                .containsEntry("OverallSDProcessStatus", "B")
                .containsEntry("TotalNetAmount", "125.00");

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(1);
        assertThat(items.get(0)).containsEntry("SalesOrderItem", "10");
    }

    @Test
    void order4500108_oneLineOrder_scenarioFallsBackToNone() {
        Map<String, Object> response = factory.create(4500108L, true);

        assertThat(header(response))
                .containsEntry("SoldToParty", "100108")
                .containsEntry("SalesOrderDate", "/Date(1788566400000)/")
                .containsEntry("OverallSDProcessStatus", "A")
                .containsEntry("TotalNetAmount", "50.00");

        assertThat(items(response)).hasSize(1);   // S/4 never returns an order without items
    }

    // ---------------------------------------------------------------------------------
    // Carton order (last digit 9): KAR is part of the recipe, not a toggleable scenario
    // ---------------------------------------------------------------------------------

    @Test
    void order4500129_isCartonOrder_withUnitKar() {
        Map<String, Object> response = factory.create(4500129L, true);

        assertThat(header(response))
                .containsEntry("SoldToParty", "100129")
                .containsEntry("SalesOrderDate", "/Date(1790380800000)/")
                .containsEntry("OverallSDProcessStatus", "A")
                .containsEntry("TotalNetAmount", "50.00");

        List<Map<String, Object>> items = items(response);
        assertThat(items).hasSize(1);
        assertThat(items.get(0)).containsEntry("RequestedQuantityUnit", "KAR");
    }

    @Test
    void order4500129_scenarioDisabled_staysKar() {
        // Design decision: KAR is real carton data. The discrepancy lives in the adapter's
        // uom_mapping table (fixed in the P12 demo), not in the mock.
        assertThat(items(factory.create(4500129L, false)).get(0))
                .containsEntry("RequestedQuantityUnit", "KAR");
    }

    // ---------------------------------------------------------------------------------
    // Boundaries
    // ---------------------------------------------------------------------------------

    @Test
    void order0_allModulosAreZero() {
        Map<String, Object> response = factory.create(0L, true);

        assertThat(header(response))
                .containsEntry("SalesOrder", "0")
                .containsEntry("SoldToParty", "100000")
                .containsEntry("SalesOrderDate", "/Date(1788220800000)/")
                .containsEntry("OverallSDProcessStatus", "A")
                .containsEntry("TotalNetAmount", "50.00");
        assertThat(items(response)).hasSize(1);
    }

    @Test
    void largestTenDigitId_noOverflow() {
        assertThat(header(factory.create(8999999999L, true)))
                .containsEntry("SalesOrder", "8999999999");
    }

    @Test
    void negativeId_isRejected() {
        assertThatThrownBy(() -> factory.create(-1L, true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------------------------------------------------------------------------------
    // Invariants over the P12 demo range: relations between fields, not recipe copies
    // ---------------------------------------------------------------------------------

    @Test
    void scenariosEnabled_neverReturnsAnOrderWithoutItems() {
        for (long n = 4500100L; n <= 4500399L; n++) {
            assertThat(items(factory.create(n, true)))
                    .as("order %d", n)
                    .isNotEmpty();
        }
    }

    @Test
    void scenariosDisabled_totalEqualsSumOfQuantitiesTimesUnitPrice() {
        for (long n = 4500100L; n <= 4500399L; n++) {
            Map<String, Object> response = factory.create(n, false);

            BigDecimal expected = items(response).stream()
                    .map(item -> new BigDecimal((String) item.get("RequestedQuantity")).multiply(UNIT_PRICE))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal actual = new BigDecimal((String) header(response).get("TotalNetAmount"));

            assertThat(actual).as("order %d", n).isEqualByComparingTo(expected);
        }
    }

    @Test
    void lineNumbersAreTenTwentyThirty_inOrder_withoutGaps() {
        for (long n = 4500100L; n <= 4500399L; n++) {
            List<Map<String, Object>> items = items(factory.create(n, true));
            for (int j = 0; j < items.size(); j++) {
                assertThat(items.get(j).get("SalesOrderItem"))
                        .as("order %d, index %d", n, j)
                        .isEqualTo(String.valueOf(10 * (j + 1)));
            }
        }
    }

    @Test
    void sameIdTwice_producesEqualResponses() {
        assertThat(factory.create(4500128L, true)).isEqualTo(factory.create(4500128L, true));
    }

    // ---------------------------------------------------------------------------------
    // Helpers: navigate the OData envelope d -> to_Item -> results
    // ---------------------------------------------------------------------------------

    private static Map<String, Object> header(Map<String, Object> response) {
        return asMap(response.get("d"));
    }

    private static List<Map<String, Object>> items(Map<String, Object> response) {
        return asList(asMap(header(response).get("to_Item")).get("results"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asList(Object value) {
        assertThat(value).isInstanceOf(List.class);
        return (List<Map<String, Object>>) value;
    }
}
package com.bardaghji.erpmigration.reconciliation.comparison;

import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;

import static java.util.stream.Collectors.toMap;

/** Lists the business differences between the ECC and the S/4 version of an order. */
@Component
public class OrderComparator {

    public List<FieldDiff> compare(CanonicalOrder ecc, CanonicalOrder s4) {
        List<FieldDiff> diffs = new ArrayList<>();
        compareValue("orderId", "orderId", ecc.orderId(), s4.orderId(), diffs);
        compareValue("customerId", "customerId", ecc.customerId(), s4.customerId(), diffs);
        compareValue("orderDate", "orderDate", ecc.orderDate(), s4.orderDate(), diffs);
        compareDecimal("totalAmount", "totalAmount", ecc.totalAmount(), s4.totalAmount(), diffs);
        compareValue("currency", "currency", ecc.currency(), s4.currency(), diffs);
        compareValue("status", "status", ecc.status(), s4.status(), diffs);
        compareItems(ecc.items(), s4.items(), diffs);
        return List.copyOf(diffs);
    }

    /** Items are paired by line number. By position, one missing line would make every following line differ. */
    private void compareItems(List<CanonicalOrderItem> ecc, List<CanonicalOrderItem> s4, List<FieldDiff> diffs) {
        Map<Integer, CanonicalOrderItem> eccLines = byLineNumber(ecc);
        Map<Integer, CanonicalOrderItem> s4Lines = byLineNumber(s4);
        TreeSet<Integer> lineNumbers = new TreeSet<>(eccLines.keySet());
        lineNumbers.addAll(s4Lines.keySet());

        for (int line : lineNumbers) {
            CanonicalOrderItem eccItem = eccLines.get(line);
            CanonicalOrderItem s4Item = s4Lines.get(line);
            String path = "items[" + line + "]";
            if (s4Item == null) {
                diffs.add(new FieldDiff("items[]", path, DiscrepancyType.MISSING_IN_S4, describe(eccItem), null));
            } else if (eccItem == null) {
                diffs.add(new FieldDiff("items[]", path, DiscrepancyType.MISSING_IN_ECC, null, describe(s4Item)));
            } else {
                compareValue("items[].sku", path + ".sku", eccItem.sku(), s4Item.sku(), diffs);
                compareDecimal("items[].quantity", path + ".quantity", eccItem.quantity(), s4Item.quantity(), diffs);
                compareValue("items[].unit", path + ".unit", eccItem.unit(), s4Item.unit(), diffs);
            }
        }
    }

    private static Map<Integer, CanonicalOrderItem> byLineNumber(List<CanonicalOrderItem> items) {
        return items.stream().collect(toMap(CanonicalOrderItem::lineNumber, Function.identity()));
    }

    private static void compareValue(String name, String path, Object ecc, Object s4, List<FieldDiff> diffs) {
        if (!ecc.equals(s4)) {
            diffs.add(new FieldDiff(name, path, DiscrepancyType.VALUE_DIFF, ecc.toString(), s4.toString()));
        }
    }

    /** compareTo, not equals: for BigDecimal.equals, 2 and 2.000 are different. */
    private static void compareDecimal(String name, String path, BigDecimal ecc, BigDecimal s4, List<FieldDiff> diffs) {
        if (ecc.compareTo(s4) != 0) {
            diffs.add(new FieldDiff(name, path, DiscrepancyType.VALUE_DIFF, ecc.toPlainString(), s4.toPlainString()));
        }
    }

    private static String describe(CanonicalOrderItem item) {
        return item.sku() + " " + item.quantity().toPlainString() + " " + item.unit();
    }
}

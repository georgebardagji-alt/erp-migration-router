package com.bardaghji.erpmigration.reconciliation.comparison;

/**
 * One difference between the two ERPs.
 *
 * @param fieldName the kind of field, without line number: items[].unit. Used to count.
 * @param fieldPath the exact place: items[20].unit. Used to investigate.
 */
public record FieldDiff(String fieldName, String fieldPath, DiscrepancyType type, String eccValue, String s4Value) {
}

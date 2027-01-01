package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Converts SAP text values to Java types. Every method takes the SAP field name,
 * so that a failure says which field is wrong. Doubtful values are refused, never repaired.
 */
public final class SapFormats {

    private SapFormats() {}

    public static String required(String field, String value) {
        if (value == null || value.isBlank()) {
            throw UnmappableOrderException.forField(field, value, null);
        }
        return value;
    }

    public static String stripLeadingZeros(String field, String value) {
        // (?!$) keeps the last character, so "0000" becomes "0" and not ""
        return required(field, value).replaceFirst("^0+(?!$)", "");
    }

    public static BigDecimal parseDecimal(String field, String value) {
        required(field, value);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw UnmappableOrderException.forField(field, value, ex);
        }
    }

    public static int parseLineNumber(String field, String value) {
        required(field, value);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw UnmappableOrderException.forField(field, value, ex);
        }
    }

    public static LocalDate parseSapDate(String field, String value) {
        required(field, value);
        try {
            // Not ofPattern("yyyyMMdd"): that one silently turns 20260230 into 28 February
            return LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException ex) {
            throw UnmappableOrderException.forField(field, value, ex);
        }
    }
}

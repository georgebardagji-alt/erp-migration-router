package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SapFormatsTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void required_rejectsMissingValues(String value) {
        assertThatThrownBy(() -> SapFormats.required("WAERK", value))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining("WAERK");
    }

    @ParameterizedTest
    @CsvSource({"0004500123,4500123", "0000000000,0", "MAT-001,MAT-001"})
    void stripLeadingZeros(String value, String expected) {
        assertThat(SapFormats.stripLeadingZeros("VBELN", value)).isEqualTo(expected);
    }

    @Test
    void parseDecimal_ignoresTrailingZeros() {
        assertThat(SapFormats.parseDecimal("KWMENG", "2.000")).isEqualByComparingTo("2");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1,5", "50.00-"})   // 50.00- is how SAP writes a negative amount
    void parseDecimal_rejectsOtherFormats(String value) {
        assertThatThrownBy(() -> SapFormats.parseDecimal("NETWR", value))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining("NETWR")
                .hasMessageContaining(value);
    }

    @Test
    void parseLineNumber() {
        assertThat(SapFormats.parseLineNumber("POSNR", "000010")).isEqualTo(10);
    }

    @Test
    void parseLineNumber_rejectsText() {
        assertThatThrownBy(() -> SapFormats.parseLineNumber("POSNR", "ABC"))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining("POSNR");
    }

    @Test
    void parseSapDate() {
        assertThat(SapFormats.parseSapDate("AUDAT", "20260920")).isEqualTo(LocalDate.of(2026, 9, 20));
    }

    @ParameterizedTest
    @ValueSource(strings = {"20260230", "00000000", "2026-09-20"})   // 30 February, SAP's empty date, ISO
    void parseSapDate_rejectsImpossibleDates(String value) {
        assertThatThrownBy(() -> SapFormats.parseSapDate("AUDAT", value))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining("AUDAT")
                .hasMessageContaining(value);
    }
}

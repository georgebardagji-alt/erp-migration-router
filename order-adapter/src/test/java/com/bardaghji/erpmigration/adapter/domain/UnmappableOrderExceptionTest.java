package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class UnmappableOrderExceptionTest {
    @Test
    void withRawPayload_keepsMessageAndAddsPayload() {
        var original = UnmappableOrderException.forField("AUDAT", "20260230", null);

        var enriched = original.withRawPayload("{\"AUDAT\":\"20260230\"}");

        assertThat(enriched).hasMessageContaining("AUDAT").hasMessageContaining("20260230");
        assertThat(enriched.getMessage()).isEqualTo(original.getMessage());
        assertThat(enriched.rawPayload()).isEqualTo("{\"AUDAT\":\"20260230\"}");
        assertThat(enriched.outcome()).isEqualTo(CallOutcome.UNMAPPABLE);
        assertThat(enriched).hasCause(original);
        assertThat(original.rawPayload()).isNull();
    }
}

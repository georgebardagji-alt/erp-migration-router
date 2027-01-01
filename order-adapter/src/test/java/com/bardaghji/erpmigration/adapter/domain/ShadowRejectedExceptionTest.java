package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class ShadowRejectedExceptionTest {
    @Test
    void shadowRejectedException_setsOutcomeAndOptionalCause() {
        Throwable cause = new IllegalStateException("mismatch");
        ShadowRejectedException ex = new ShadowRejectedException("Shadow rejected order", cause);

        assertThat(ex)
                .isInstanceOf(IntegrationException.class)
                .hasMessage("Shadow rejected order")
                .hasCause(cause);
        assertThat(ex.outcome()).isEqualTo(CallOutcome.REJECTED);
        assertThat(ex.rawPayload()).isNull();
    }
}

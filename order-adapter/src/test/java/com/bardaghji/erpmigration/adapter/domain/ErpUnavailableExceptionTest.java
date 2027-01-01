package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class ErpUnavailableExceptionTest {
    @Test
    void erpUnavailableException_requiresCauseAndSetsOutcome() {
        Throwable cause = new java.net.SocketTimeoutException("read timed out");
        ErpUnavailableException ex = new ErpUnavailableException("ERP unreachable", cause);

        assertThat(ex)
                .isInstanceOf(IntegrationException.class)
                .hasMessage("ERP unreachable")
                .hasCause(cause);
        assertThat(ex.outcome()).isEqualTo(CallOutcome.ERP_UNAVAILABLE);
        assertThat(ex.rawPayload()).isNull();

        assertThatThrownBy(() -> new ErpUnavailableException("ERP unreachable", null))
                .isInstanceOf(NullPointerException.class);
    }
}

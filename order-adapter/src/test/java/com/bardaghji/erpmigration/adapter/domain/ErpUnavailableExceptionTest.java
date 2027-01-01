package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

class ErpUnavailableExceptionTest {

    @Test
    void keepsTheCauseAndSetsOutcome() {
        Throwable cause = new SocketTimeoutException("read timed out");

        ErpUnavailableException ex = new ErpUnavailableException("ERP unreachable", cause);

        assertThat(ex).hasMessage("ERP unreachable").hasCause(cause);
        assertThat(ex.outcome()).isEqualTo(CallOutcome.ERP_UNAVAILABLE);
    }

    @Test
    void acceptsNoCause_whenTheErpAnsweredWithAnErrorStatus() {
        assertThat(new ErpUnavailableException("ECC answered HTTP 500", null)).hasNoCause();
    }
}

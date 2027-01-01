package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class OrderNotFoundExceptionTest {
    @Test
    void orderNotFoundException_setsOutcomeOrderIdAndCause() {
        Throwable cause = new RuntimeException("404 from ECC");
        OrderNotFoundException ex = new OrderNotFoundException("4500123", cause);

        assertThat(ex)
                .isInstanceOf(IntegrationException.class)
                .hasMessageContaining("4500123")
                .hasCause(cause);
        assertThat(ex.getOrderId()).isEqualTo("4500123");
        assertThat(ex.outcome()).isEqualTo(CallOutcome.NOT_FOUND);
        assertThat(ex.rawPayload()).isNull();
    }
}

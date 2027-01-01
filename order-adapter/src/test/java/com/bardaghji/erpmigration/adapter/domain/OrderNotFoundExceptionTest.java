package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallOutcome;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderNotFoundExceptionTest {

    @Test
    void namesTheOrderAndSetsOutcome() {
        OrderNotFoundException ex = new OrderNotFoundException("4500123");

        assertThat(ex).hasMessageContaining("4500123");
        assertThat(ex.outcome()).isEqualTo(CallOutcome.NOT_FOUND);
        assertThat(ex.rawPayload()).isNull();
    }
}

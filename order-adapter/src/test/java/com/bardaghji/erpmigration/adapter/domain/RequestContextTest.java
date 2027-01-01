package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestContextTest {

    private static final String VALID_ID = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01";

    @Test
    void buildsContextForLegacyPrimaryCallOnEcc() {
        RequestContext ctx = RequestContext.from(VALID_ID, "LEGACY", "PRIMARY", "wms-client", "DE01", "4500123", ErpSystem.ECC);

        assertThat(ctx.correlationId()).isEqualTo(VALID_ID);
        assertThat(ctx.warehouseCode()).isEqualTo("DE01");
        assertThat(ctx.orderId()).isEqualTo("4500123");
        assertThat(ctx.phase()).isEqualTo(MigrationPhase.LEGACY);
        assertThat(ctx.mode()).isEqualTo(CallMode.PRIMARY);
        assertThat(ctx.clientId()).isEqualTo("wms-client");
    }

    @Test
    void acceptsShadowCallOnS4() {
        RequestContext ctx = RequestContext.from(VALID_ID, "SHADOW", "SHADOW", "wms-client", "BE01", "4500123", ErpSystem.S4);

        assertThat(ctx.phase()).isEqualTo(MigrationPhase.SHADOW);
        assertThat(ctx.mode()).isEqualTo(CallMode.SHADOW);
    }

    @Test
    void acceptsMissingClientId() {
        RequestContext ctx = RequestContext.from(VALID_ID, "LEGACY", "PRIMARY", null, "DE01", "4500123", ErpSystem.ECC);

        assertThat(ctx.clientId()).isNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaa01",    // 31 characters
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAA01"    // uppercase
    })
    void rejectsInvalidCorrelationId(String correlationId) {
        assertThatThrownBy(() -> RequestContext.from(correlationId, "LEGACY", "PRIMARY", null, "DE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Correlation-Id");
    }

    @ParameterizedTest
    @ValueSource(strings = {"be01", "BE1"})
    void rejectsInvalidWarehouseCode(String warehouseCode) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "PRIMARY", null, warehouseCode, "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("Warehouse code");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC", "12345654321"})
    void rejectsInvalidOrderId(String orderId) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "PRIMARY", null, "DE01", orderId, ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("Order ID");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "FOO")
    void rejectsMissingOrUnknownPhase(String phase) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, phase, "PRIMARY", null, "DE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Migration-Phase");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "FOO")
    void rejectsMissingOrUnknownMode(String mode) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", mode, null, "DE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Call-Mode");
    }

    @Test
    void rejectsShadowModeOnEcc() {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "SHADOW", "SHADOW", null, "BE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("ECC adapter");
    }

    @Test
    void rejectsShadowModeOutsideShadowPhase() {
        // S4 on purpose: with ECC, the previous rule would reject the call first
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "SHADOW", null, "BE01", "4500123", ErpSystem.S4))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("requires the SHADOW migration phase");
    }
}

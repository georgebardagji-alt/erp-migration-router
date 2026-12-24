package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;

import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.AssertionsForClassTypes.*;

public class RequestContextTest {
    private static final String VALID_ID =  "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01";

    //TEST 1 ECC, LEGACY, PRIMARY, DE01, 4500123
    @Test
    void rejectsShadowModeOnEcc() {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "SHADOW", "SHADOW", null, "BE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("ECC adapter");
    }
    //TEST 2 S4, SHADOW phase, SHADOW mode
    @Test
    void acceptsShadowModeOnS4() {
        assertThatCode(() -> RequestContext.from(VALID_ID, "SHADOW", "SHADOW", "12234", "BE01", "4500123", ErpSystem.S4))
                .doesNotThrowAnyException();
    }
    //TEST 3 client ID null
    @Test
    void acceptsClientIdNull() {
        assertThatCode(() -> RequestContext.from(VALID_ID, "SHADOW", "SHADOW", null, "BE01", "4500123", ErpSystem.S4))
                .doesNotThrowAnyException();
    }
    // TEST 4 correlation ID: null, 31 characters, uppercase
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaa01",    // 31 characters
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAA01"    // uppercase
    })
    void rejectsInvalidCorrelationId(String invalidId) {
        assertThatThrownBy(() -> RequestContext.from(invalidId, "LEGACY", "PRIMARY", null, "DE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Correlation-Id");
    }
    //TEST 5 warehouse: be01, BE1
    @ParameterizedTest
    @ValueSource(strings = {
            "be01",
            "BE1"
    })
    void rejectsSmallCaseWarehouseNumber(String smallCaseWarehouse) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "LEGACY", null, smallCaseWarehouse, "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("Warehouse code must");
    }
    //TEST 6 order ID: ABC, 11 digits
    @ParameterizedTest
    @ValueSource(strings = {
            "ABC",
            "12345654321"
    })
    void rejectsWrongOrderIdFormat(String wrongId) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "LEGACY", null, "FR10", wrongId, ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("Order ID must be 1");
    }
    //TEST 7 phase: null, FOO
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "FOO"
    })
    void acceptsPhaseNull(String phase) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, phase, "SHADOW", null, "BE01", "4500123", ErpSystem.S4))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Migration-Phase");
    }
    //TEST 8 mode: null, FOO
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "FOO"
    })
    void acceptsModeNull(String mode) {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "SHADOW", mode, null, "BE01", "4500123", ErpSystem.S4))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("X-Call-Mode");
    }
    //TEST 9 ECC with mode SHADOW, phase SHADOW
    @Test
    void rejectsShadowModeAndPhaseShadowOnEcc() {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "SHADOW", "SHADOW", null, "BE01", "4500123", ErpSystem.ECC))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("The ECC adapter does not accept SHADOW calls");
    }
    //TEST 10 S4 with mode SHADOW, phase LEGACY
    @Test
    void rejectsShadowModeAndPhaseLegacyOnS4() {
        assertThatThrownBy(() -> RequestContext.from(VALID_ID, "LEGACY", "SHADOW", null, "BE01", "4500123", ErpSystem.S4))
                .isInstanceOf(InvalidRequestContextException.class)
                .hasMessageContaining("SHADOW mode requires the SHADOW migration phase");
    }
    // TEST11 ECC Legacy Primary mode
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
}

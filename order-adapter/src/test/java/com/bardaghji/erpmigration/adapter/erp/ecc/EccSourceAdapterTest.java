package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.mapping.UomTestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EccSourceAdapterTest {

    private final EccClient client = mock(EccClient.class);
    private final EccSourceAdapter adapter =
            new EccSourceAdapter(client, new EccOrderMapper(UomTestData.units()), JsonMapper.builder().build());

    @Test
    void returnsTheCanonicalOrderAndTheRawPayload() throws IOException {
        String json = new ClassPathResource("ecc/4500123.json").getContentAsString(StandardCharsets.UTF_8);
        when(client.getSalesOrder("4500123")).thenReturn(json);

        ErpFetchResult result = adapter.fetch("4500123");

        assertThat(result.rawPayload()).isEqualTo(json);
        assertThat(result.order().orderId()).isEqualTo("4500123");
        assertThat(result.order().customerId()).isEqualTo("100123");
        assertThat(result.order().totalAmount()).isEqualByComparingTo("50");
        assertThat(result.order().items()).hasSize(1);
    }

    @Test
    void attachesTheRawPayloadToAnUnmappableOrder() {
        when(client.getSalesOrder("4500123")).thenReturn("{\"VBELN\":\"\"}");

        assertThatThrownBy(() -> adapter.fetch("4500123"))
                .asInstanceOf(type(UnmappableOrderException.class))
                .satisfies(ex -> assertThat(ex.rawPayload()).isEqualTo("{\"VBELN\":\"\"}"))
                .satisfies(ex -> assertThat(ex).hasMessageContaining("VBELN"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "null", "<html>Maintenance</html>"})
    void rejectsABodyThatIsNotAnOrder_withoutRawPayload(String body) {
        when(client.getSalesOrder("4500123")).thenReturn(body);

        assertThatThrownBy(() -> adapter.fetch("4500123"))
                .asInstanceOf(type(UnmappableOrderException.class))
                .satisfies(ex -> assertThat(ex.rawPayload()).isNull())
                .satisfies(ex -> assertThat(ex).hasMessageContaining("body"));
    }
}

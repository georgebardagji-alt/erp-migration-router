package com.bardaghji.erpmigration.adapter.erp.s4;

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

class S4SourceAdapterTest {

    private final S4Client client = mock(S4Client.class);
    private final S4SourceAdapter adapter =
            new S4SourceAdapter(client, new S4OrderMapper(UomTestData.units()), JsonMapper.builder().build());

    @Test
    void returnsTheCanonicalOrderAndTheRawPayload() throws IOException {
        String json = new ClassPathResource("s4/4500124.json").getContentAsString(StandardCharsets.UTF_8);
        when(client.getSalesOrder("4500124")).thenReturn(json);

        ErpFetchResult result = adapter.fetch("4500124");

        assertThat(result.rawPayload()).isEqualTo(json);
        assertThat(result.order().orderId()).isEqualTo("4500124");
        assertThat(result.order().items()).hasSize(2);
    }

    @Test
    void attachesTheRawPayload_whenTheLinesWereNotExpanded() {
        String json = """
                {"d":{"SalesOrder":"4500123","SoldToParty":"100123","SalesOrderDate":"/Date(1789862400000)/",\
                "TotalNetAmount":"50.00","TransactionCurrency":"EUR","OverallSDProcessStatus":"A",\
                "to_Item":{"__deferred":{"uri":"A_SalesOrder('4500123')/to_Item"}}}}""";
        when(client.getSalesOrder("4500123")).thenReturn(json);

        assertThatThrownBy(() -> adapter.fetch("4500123"))
                .asInstanceOf(type(UnmappableOrderException.class))
                .satisfies(ex -> assertThat(ex.rawPayload()).isEqualTo(json))
                .satisfies(ex -> assertThat(ex).hasMessageContaining("to_Item"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "null", "{}", "<html>Maintenance</html>"})
    void rejectsABodyThatIsNotAnOrder(String body) {
        when(client.getSalesOrder("4500123")).thenReturn(body);

        assertThatThrownBy(() -> adapter.fetch("4500123"))
                .asInstanceOf(type(UnmappableOrderException.class))
                .satisfies(ex -> assertThat(ex.rawPayload()).isNull());
    }
}

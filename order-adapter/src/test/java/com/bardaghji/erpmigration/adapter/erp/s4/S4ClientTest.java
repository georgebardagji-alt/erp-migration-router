package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** URL and status handling. Timeouts come from ErpRestClients, shared with ECC (see EccClientTimeoutTest). */
class S4ClientTest {

    private MockRestServiceServer server;
    private S4Client client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://s4.test");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new S4Client(builder.build());
    }

    private static String path(String orderId) {
        return "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('" + orderId + "')?$expand=to_Item";
    }

    @Test
    void returnsTheBodyUnchanged() {
        server.expect(requestTo("http://s4.test" + path("4500123")))
                .andRespond(withSuccess("{ \"SalesOrder\": \"4500123\" }", MediaType.APPLICATION_JSON));

        assertThat(client.getSalesOrder("4500123")).isEqualTo("{ \"SalesOrder\": \"4500123\" }");
    }

    @Test
    void translates404() {
        server.expect(requestTo("http://s4.test" + path("9900001"))).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getSalesOrder("9900001")).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void translates500() {
        server.expect(requestTo("http://s4.test" + path("4500123")))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.getSalesOrder("4500123"))
                .isInstanceOf(ErpUnavailableException.class)
                .hasMessageContaining("500");
    }

    @Test
    void translatesIoErrorAndKeepsTheCause() {
        server.expect(requestTo("http://s4.test" + path("4500123")))
                .andRespond(withException(new IOException("boom")));

        assertThatThrownBy(() -> client.getSalesOrder("4500123"))
                .isInstanceOf(ErpUnavailableException.class)
                .hasRootCauseMessage("boom");
    }
}

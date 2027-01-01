package com.bardaghji.erpmigration.adapter.erp.ecc;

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

/** Status handling only: the mock server replaces the HTTP layer, so timeouts are tested in EccClientTimeoutTest. */
class EccClientTest {

    private MockRestServiceServer server;
    private EccClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ecc.test");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new EccClient(builder.build());
    }

    @Test
    void returnsTheBodyUnchanged() {
        server.expect(requestTo("http://ecc.test/sap/ecc/salesorders/4500123"))
                .andRespond(withSuccess("{ \"VBELN\": \"0004500123\" }", MediaType.APPLICATION_JSON));

        assertThat(client.getSalesOrder("4500123")).isEqualTo("{ \"VBELN\": \"0004500123\" }");
    }

    @Test
    void translates404() {
        server.expect(requestTo("http://ecc.test/sap/ecc/salesorders/9900001")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getSalesOrder("9900001")).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void translates500() {
        server.expect(requestTo("http://ecc.test/sap/ecc/salesorders/4500123"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.getSalesOrder("4500123"))
                .isInstanceOf(ErpUnavailableException.class)
                .hasMessageContaining("500");
    }

    @Test
    void translatesIoErrorAndKeepsTheCause() {
        server.expect(requestTo("http://ecc.test/sap/ecc/salesorders/4500123"))
                .andRespond(withException(new IOException("boom")));

        assertThatThrownBy(() -> client.getSalesOrder("4500123"))
                .isInstanceOf(ErpUnavailableException.class)
                .hasRootCauseMessage("boom");
    }
}

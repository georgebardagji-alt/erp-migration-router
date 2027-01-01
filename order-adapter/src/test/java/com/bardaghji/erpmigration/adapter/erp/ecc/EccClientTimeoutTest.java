package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses the real HTTP client built by EccConfiguration, against a server that accepts connections but never answers. */
class EccClientTimeoutTest {

    @Test
    @Timeout(5)
    void givesUpWhenEccDoesNotAnswer() throws IOException {
        try (ServerSocket silentServer = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            var endpoint = new ErpProperties.Endpoint(URI.create("http://127.0.0.1:" + silentServer.getLocalPort()));
            var timeouts = new ErpProperties.Timeouts(Duration.ofSeconds(1), Duration.ofMillis(200));
            EccClient client = new EccConfiguration().eccClient(new ErpProperties(endpoint, endpoint, timeouts));

            assertThatThrownBy(() -> client.getSalesOrder("4500123")).isInstanceOf(ErpUnavailableException.class);
        }
    }
}

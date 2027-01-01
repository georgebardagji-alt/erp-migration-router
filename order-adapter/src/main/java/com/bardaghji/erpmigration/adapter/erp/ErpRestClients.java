package com.bardaghji.erpmigration.adapter.erp;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;

/** Same HTTP settings for every ERP: no call may wait longer than the configured timeouts. */
public final class ErpRestClients {

    private ErpRestClients() {}

    public static RestClient create(URI baseUrl, ErpProperties.Timeouts timeouts) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeouts.connect())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeouts.read());

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}

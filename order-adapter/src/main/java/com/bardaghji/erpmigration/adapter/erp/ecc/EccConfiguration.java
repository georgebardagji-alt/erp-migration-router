package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;

/** All ECC beans. None of them exists when the container runs with adapter.erp-system=S4. */
@Configuration
@ConditionalOnProperty(name = "adapter.erp-system", havingValue = "ECC")
class EccConfiguration {

    @Bean
    EccClient eccClient(ErpProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeouts().connect())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeouts().read());

        return new EccClient(RestClient.builder()
                .baseUrl(properties.ecc().baseUrl())
                .requestFactory(requestFactory)
                .build());
    }

    @Bean
    EccSourceAdapter eccSourceAdapter(EccClient client, JsonMapper jsonMapper) {
        return new EccSourceAdapter(client, new EccOrderMapper(), jsonMapper);
    }
}

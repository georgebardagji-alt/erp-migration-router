package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import com.bardaghji.erpmigration.adapter.erp.ErpRestClients;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/** All S/4 beans. None of them exists when the container runs with adapter.erp-system=ECC. */
@Configuration
@ConditionalOnProperty(name = "adapter.erp-system", havingValue = "S4")
class S4Configuration {

    @Bean
    S4Client s4Client(ErpProperties properties) {
        return new S4Client(ErpRestClients.create(properties.s4().baseUrl(), properties.timeouts()));
    }

    @Bean
    S4SourceAdapter s4SourceAdapter(S4Client client, UomMappingService uomMappingService, JsonMapper jsonMapper) {
        return new S4SourceAdapter(client, new S4OrderMapper(uomMappingService), jsonMapper);
    }
}

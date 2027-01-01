package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.config.ErpProperties;
import com.bardaghji.erpmigration.adapter.erp.ErpRestClients;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/** All ECC beans. None of them exists when the container runs with adapter.erp-system=S4. */
@Configuration
@ConditionalOnProperty(name = "adapter.erp-system", havingValue = "ECC")
class EccConfiguration {

    @Bean
    EccClient eccClient(ErpProperties properties) {
        return new EccClient(ErpRestClients.create(properties.ecc().baseUrl(), properties.timeouts()));
    }

    @Bean
    EccSourceAdapter eccSourceAdapter(EccClient client, UomMappingService uomMappingService, JsonMapper jsonMapper) {
        return new EccSourceAdapter(client, new EccOrderMapper(uomMappingService), jsonMapper);
    }
}

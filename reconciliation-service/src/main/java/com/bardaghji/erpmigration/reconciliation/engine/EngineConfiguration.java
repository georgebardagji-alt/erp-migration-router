package com.bardaghji.erpmigration.reconciliation.engine;

import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
class EngineConfiguration {

    @Bean
    CanonicalSerializer canonicalSerializer() {
        return new CanonicalSerializer();
    }
}

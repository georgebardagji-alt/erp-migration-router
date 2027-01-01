package com.bardaghji.erpmigration.adapter.config;

import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** CanonicalSerializer comes from a plain library, so nothing registers it as a bean unless we do it here. */
@Configuration
public class CanonicalConfiguration {

    @Bean
    public CanonicalSerializer canonicalSerializer() {
        return new CanonicalSerializer();
    }
}

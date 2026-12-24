package com.bardaghji.erpmigration.mocks4;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("mock.s4.scenarios")
public record ScenarioProperties(@DefaultValue("true") boolean enabled) {
}

package com.bardaghji.erpmigration.adapter.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties("erp")
public record ErpProperties(@NotNull @Valid Endpoint ecc, @NotNull @Valid Endpoint s4, @NotNull @Valid Timeouts timeouts) {
    public record Endpoint(@NotNull URI baseUrl) {}
    public record Timeouts(@NotNull Duration connect, @NotNull Duration read) {}
}

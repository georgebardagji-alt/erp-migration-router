package com.bardaghji.erpmigration.adapter.config;

import com.bardaghji.erpmigration.contract.ErpSystem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties("adapter")
public record AdapterProperties(@NotNull ErpSystem erpSystem) {}

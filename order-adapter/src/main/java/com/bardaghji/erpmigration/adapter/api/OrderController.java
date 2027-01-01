package com.bardaghji.erpmigration.adapter.api;

import com.bardaghji.erpmigration.adapter.application.OrderIntegrationService;
import com.bardaghji.erpmigration.adapter.config.AdapterProperties;
import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final OrderIntegrationService service;
    private final CanonicalSerializer serializer;
    private final AdapterProperties properties;

    public OrderController(OrderIntegrationService service, CanonicalSerializer serializer, AdapterProperties properties) {
        this.service = service;
        this.serializer = serializer;
        this.properties = properties;
    }

    @GetMapping(path = "/internal/orders/{warehouseCode}/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getOrder(@PathVariable String warehouseCode,
                           @PathVariable String orderId,
                           @RequestHeader(name = CORRELATION_ID_HEADER, required = false) String correlationId,
                           @RequestHeader(name = "X-Migration-Phase", required = false) String phase,
                           @RequestHeader(name = "X-Call-Mode", required = false) String mode,
                           @RequestHeader(name = "X-Client-Id", required = false) String clientId) {
        RequestContext context = RequestContext.from(
                correlationId, phase, mode, clientId, warehouseCode, orderId, properties.erpSystem());
        return serializer.toJson(service.handle(context));
    }
}

package com.bardaghji.erpmigration.adapter.api;

import com.bardaghji.erpmigration.adapter.application.OrderIntegrationService;
import com.bardaghji.erpmigration.adapter.config.AdapterProperties;
import com.bardaghji.erpmigration.adapter.config.CanonicalConfiguration;
import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.IntegrationException;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import com.bardaghji.erpmigration.adapter.domain.ShadowRejectedException;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import com.bardaghji.erpmigration.canonical.CanonicalOrderItem;
import com.bardaghji.erpmigration.canonical.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.CannotCreateTransactionException;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(CanonicalConfiguration.class)
@EnableConfigurationProperties(AdapterProperties.class)
class OrderControllerTest {

    private static final String CORRELATION_ID = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa01";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private OrderIntegrationService service;

    private static MockHttpServletRequestBuilder orderRequest(String mode) {
        return get("/internal/orders/DE01/4500123")
                .header("X-Correlation-Id", CORRELATION_ID)
                .header("X-Migration-Phase", "LEGACY")
                .header("X-Call-Mode", mode);
    }

    @Test
    void returnsTheExactCanonicalJson() throws Exception {
        // 50.00 and 2.000 on purpose: the body must contain the normalized values "50" and "2"
        when(service.handle(any())).thenReturn(new CanonicalOrder("4500123", "100123", LocalDate.of(2026, 9, 20),
                new BigDecimal("50.00"), "EUR", OrderStatus.OPEN,
                List.of(new CanonicalOrderItem(10, "MAT-001", new BigDecimal("2.000"), "EA"))));

        mvc.perform(orderRequest("PRIMARY"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string("""
                        {"currency":"EUR","customerId":"100123",\
                        "items":[{"lineNumber":10,"quantity":"2","sku":"MAT-001","unit":"EA"}],\
                        "orderDate":"2026-09-20","orderId":"4500123","status":"OPEN","totalAmount":"50"}"""));
    }

    @Test
    void returns400_whenHeadersAreMissing() throws Exception {
        mvc.perform(get("/internal/orders/DE01/4500123"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(containsString("X-Correlation-Id")));
    }

    @Test
    void returns400_whenEccReceivesAShadowCall() throws Exception {
        mvc.perform(orderRequest("SHADOW"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://erp-migration.local/problems/invalid-request-context"))
                .andExpect(jsonPath("$.correlationId").value(CORRELATION_ID));
    }

    static Stream<Arguments> integrationFailures() {
        return Stream.of(
                Arguments.of(new OrderNotFoundException("4500123"), 404, "order-not-found"),
                Arguments.of(UnmappableOrderException.forField("GBSTK", "X", null), 422, "unmappable-order"),
                Arguments.of(new ErpUnavailableException("ECC call failed", null), 503, "erp-unavailable"),
                Arguments.of(new ShadowRejectedException("bulkhead full", null), 503, "shadow-rejected"));
    }

    @ParameterizedTest
    @MethodSource("integrationFailures")
    void translatesEachFailureToProblemDetails(IntegrationException failure, int status, String type) throws Exception {
        when(service.handle(any())).thenThrow(failure);

        mvc.perform(orderRequest("PRIMARY"))
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://erp-migration.local/problems/" + type))
                .andExpect(jsonPath("$.correlationId").value(CORRELATION_ID));
    }

    static Stream<RuntimeException> databaseFailures() {
        return Stream.of(
                new CannotCreateTransactionException("Could not open JPA EntityManager"),   // no connection
                new QueryTimeoutException("query timed out"));
    }

    @ParameterizedTest
    @MethodSource("databaseFailures")
    void returns503_whenTheUnitsTableCannotBeRead(RuntimeException failure) throws Exception {
        when(service.handle(any())).thenThrow(failure);

        mvc.perform(orderRequest("PRIMARY"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("https://erp-migration.local/problems/database-unavailable"))
                .andExpect(jsonPath("$.correlationId").value(CORRELATION_ID));
    }

    @Test
    void neverExposesTheInternalErpUrl() throws Exception {
        when(service.handle(any())).thenThrow(new ErpUnavailableException(
                "I/O error on http://mock-ecc:8080", new IOException("http://mock-ecc:8080 refused")));

        mvc.perform(orderRequest("PRIMARY"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(not(containsString("mock-ecc"))));
    }
}

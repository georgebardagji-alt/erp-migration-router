package com.bardaghji.erpmigration.adapter.erp;

import com.bardaghji.erpmigration.adapter.erp.ecc.EccOrderMapper;
import com.bardaghji.erpmigration.adapter.erp.ecc.EccSalesOrder;
import com.bardaghji.erpmigration.adapter.erp.s4.S4OrderMapper;
import com.bardaghji.erpmigration.adapter.erp.s4.S4SalesOrderResponse;
import com.bardaghji.erpmigration.adapter.mapping.UomMappingService;
import com.bardaghji.erpmigration.adapter.mapping.UomTestData;
import com.bardaghji.erpmigration.canonical.CanonicalSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The central promise of the project: the same business order, read from ECC or from S/4, gives the same JSON.
 * The input files are real answers of the two mocks.
 */
class CrossErpMappingTest {

    private final UomMappingService units = UomTestData.units();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final CanonicalSerializer serializer = new CanonicalSerializer();

    @Test
    void sameOrderFromBothErps_givesTheSameCanonicalJson() throws IOException {
        // Written by hand: comparing only ECC with S/4 would miss a mistake made in both mappers
        String expected = """
                {"currency":"EUR","customerId":"100124",\
                "items":[{"lineNumber":10,"quantity":"2","sku":"MAT-001","unit":"EA"},\
                {"lineNumber":20,"quantity":"3","sku":"MAT-002","unit":"EA"}],\
                "orderDate":"2026-09-21","orderId":"4500124","status":"IN_PROGRESS","totalAmount":"125"}""";

        assertThat(fromEcc("4500124")).isEqualTo(expected);
        assertThat(fromS4("4500124")).isEqualTo(expected);
    }

    @Test
    void oneCentOfDifference_isVisible() throws IOException {
        assertThat(fromEcc("4500127")).contains("\"totalAmount\":\"125\"");
        assertThat(fromS4("4500127")).contains("\"totalAmount\":\"125.01\"");
    }

    private String fromEcc(String orderId) throws IOException {
        EccSalesOrder order = jsonMapper.readValue(read("ecc/" + orderId + ".json"), EccSalesOrder.class);
        return serializer.toJson(new EccOrderMapper(units).toCanonical(order));
    }

    private String fromS4(String orderId) throws IOException {
        S4SalesOrderResponse response = jsonMapper.readValue(read("s4/" + orderId + ".json"), S4SalesOrderResponse.class);
        return serializer.toJson(new S4OrderMapper(units).toCanonical(response.d()));
    }

    private static String read(String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
    }
}

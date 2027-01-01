package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** HTTP only: returns the body as text, so the raw payload can be kept as evidence. */
class EccClient {

    private final RestClient restClient;

    EccClient(RestClient restClient) {
        this.restClient = restClient;
    }

    String getSalesOrder(String orderId) {
        try {
            return restClient.get()
                    .uri("/sap/ecc/salesorders/{vbeln}", orderId)
                    .retrieve()
                    .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, response) -> {
                        throw new OrderNotFoundException(orderId);
                    })
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new ErpUnavailableException("ECC answered HTTP " + response.getStatusCode().value(), null);
                    })
                    .body(String.class);
        } catch (RestClientException ex) {
            // Parent of ResourceAccessException: also covers a connection lost while reading the body
            throw new ErpUnavailableException("ECC call failed", ex);
        }
    }
}

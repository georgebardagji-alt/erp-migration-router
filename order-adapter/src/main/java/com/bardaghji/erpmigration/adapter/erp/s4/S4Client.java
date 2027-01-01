package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.domain.ErpUnavailableException;
import com.bardaghji.erpmigration.adapter.domain.OrderNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** HTTP only: returns the body as text, so the raw payload can be kept as evidence. */
class S4Client {

    // $expand=to_Item: without it, OData sends only a link to the order lines
    private static final String ORDER_URI =
            "/sap/opu/odata/sap/API_SALES_ORDER_SRV/A_SalesOrder('{salesOrder}')?$expand=to_Item";

    private final RestClient restClient;

    S4Client(RestClient restClient) {
        this.restClient = restClient;
    }

    String getSalesOrder(String orderId) {
        try {
            return restClient.get()
                    .uri(ORDER_URI, orderId)
                    .retrieve()
                    .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, response) -> {
                        throw new OrderNotFoundException(orderId);
                    })
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new ErpUnavailableException("S/4 answered HTTP " + response.getStatusCode().value(), null);
                    })
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new ErpUnavailableException("S/4 call failed", ex);
        }
    }
}

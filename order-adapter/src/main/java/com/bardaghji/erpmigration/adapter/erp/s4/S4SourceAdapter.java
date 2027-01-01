package com.bardaghji.erpmigration.adapter.erp.s4;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.mapping.SapFormats;
import com.bardaghji.erpmigration.contract.ErpSystem;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class S4SourceAdapter implements ErpSourceAdapter {

    private final S4Client client;
    private final S4OrderMapper mapper;
    private final JsonMapper jsonMapper;

    S4SourceAdapter(S4Client client, S4OrderMapper mapper, JsonMapper jsonMapper) {
        this.client = client;
        this.mapper = mapper;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public ErpSystem system() {
        return ErpSystem.S4;
    }

    @Override
    public ErpFetchResult fetch(String orderId) {
        String rawPayload = client.getSalesOrder(orderId);
        S4SalesOrder source = parse(rawPayload);
        try {
            return new ErpFetchResult(rawPayload, mapper.toCanonical(source));
        } catch (UnmappableOrderException ex) {
            throw ex.withRawPayload(rawPayload);
        }
    }

    private S4SalesOrder parse(String rawPayload) {
        S4SalesOrderResponse response;
        try {
            response = jsonMapper.readValue(SapFormats.required("body", rawPayload), S4SalesOrderResponse.class);
        } catch (JacksonException ex) {
            // No raw payload attached: erp_call.raw_payload is a JSON column and would refuse this text (P6)
            throw UnmappableOrderException.forField("body", "not a valid S/4 sales order", ex);
        }
        if (response == null || response.d() == null) {
            throw UnmappableOrderException.forField("d", "null", null);
        }
        return response.d();
    }
}

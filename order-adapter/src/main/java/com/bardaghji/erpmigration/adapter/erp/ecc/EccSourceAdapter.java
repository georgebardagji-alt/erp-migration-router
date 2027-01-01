package com.bardaghji.erpmigration.adapter.erp.ecc;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.adapter.mapping.SapFormats;
import com.bardaghji.erpmigration.contract.ErpSystem;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class EccSourceAdapter implements ErpSourceAdapter {

    private final EccClient client;
    private final EccOrderMapper mapper;
    private final JsonMapper jsonMapper;

    EccSourceAdapter(EccClient client, EccOrderMapper mapper, JsonMapper jsonMapper) {
        this.client = client;
        this.mapper = mapper;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public ErpSystem system() {
        return ErpSystem.ECC;
    }

    @Override
    public ErpFetchResult fetch(String orderId) {
        String rawPayload = client.getSalesOrder(orderId);
        EccSalesOrder source = parse(rawPayload);
        try {
            return new ErpFetchResult(rawPayload, mapper.toCanonical(source));
        } catch (UnmappableOrderException ex) {
            throw ex.withRawPayload(rawPayload);
        }
    }

    private EccSalesOrder parse(String rawPayload) {
        EccSalesOrder source;
        try {
            source = jsonMapper.readValue(SapFormats.required("body", rawPayload), EccSalesOrder.class);
        } catch (JacksonException ex) {
            // No raw payload attached: erp_call.raw_payload is a JSON column and would refuse this text (P6)
            throw UnmappableOrderException.forField("body", "not a valid ECC sales order", ex);
        }
        if (source == null) {   // the body was the JSON literal null
            throw UnmappableOrderException.forField("body", "null", null);
        }
        return source;
    }
}

package com.bardaghji.erpmigration.adapter.application;

import com.bardaghji.erpmigration.adapter.domain.RequestContext;
import com.bardaghji.erpmigration.adapter.erp.ErpSourceAdapter;
import com.bardaghji.erpmigration.canonical.CanonicalOrder;
import org.springframework.stereotype.Service;

/** Does not know which ERP it talks to. Recording is added in P6, circuit breakers in P7. */
@Service
public class OrderIntegrationService {

    private final ErpSourceAdapter adapter;

    public OrderIntegrationService(ErpSourceAdapter adapter) {
        this.adapter = adapter;
    }

    public CanonicalOrder handle(RequestContext context) {
        return adapter.fetch(context.orderId()).order();
    }
}

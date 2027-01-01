package com.bardaghji.erpmigration.adapter.erp;

import com.bardaghji.erpmigration.adapter.domain.ErpFetchResult;
import com.bardaghji.erpmigration.contract.ErpSystem;

/** One implementation per ERP. Exactly one is active per container, chosen by adapter.erp-system. */
public interface ErpSourceAdapter {

    ErpSystem system();

    ErpFetchResult fetch(String orderId);
}

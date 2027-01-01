package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.canonical.CanonicalOrder;

/** The ERP answer as received, and the same order in canonical form. */
public record ErpFetchResult(String rawPayload, CanonicalOrder order) {}

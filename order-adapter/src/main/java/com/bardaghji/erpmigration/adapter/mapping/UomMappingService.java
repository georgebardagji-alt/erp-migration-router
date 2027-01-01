package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.persistence.UomMapping;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingId;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingRepository;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/** Translates an ERP unit code to the canonical unit, with a 60-second cache in front of the table. */
@Service
public class UomMappingService {

    private static final long TTL_SECONDS = 60;

    private final UomMappingRepository repository;
    private final Cache<UomMappingId, String> cache;

    @Autowired
    public UomMappingService(UomMappingRepository repository) {
        this(repository, Ticker.systemTicker());
    }

    /** The ticker is the clock of the cache: tests pass their own, so they do not wait 60 seconds. */
    UomMappingService(UomMappingRepository repository, Ticker ticker) {
        this.repository = repository;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(TTL_SECONDS, TimeUnit.SECONDS)
                .ticker(ticker)
                .build();
    }

    public String toCanonical(ErpSystem erpSystem, String field, String sourceUnit) {
        UomMappingId id = new UomMappingId(erpSystem, SapFormats.required(field, sourceUnit));
        // A null result is not cached, so a newly inserted row works immediately
        String canonicalUnit = cache.get(id, key -> repository.findById(key).map(UomMapping::getCanonicalUnit).orElse(null));
        if (canonicalUnit == null) {
            throw UnmappableOrderException.forField(field, sourceUnit, null);
        }
        return canonicalUnit;
    }
}

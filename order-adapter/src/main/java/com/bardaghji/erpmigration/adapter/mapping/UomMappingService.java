package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.persistence.UomMapping;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingId;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingRepository;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Translates an ERP unit code to the canonical unit, with a 60-second cache in front of the table.
 * If the database is down, the last known value is used: units almost never change, and orders must go on.
 */
@Service
public class UomMappingService {

    private static final Logger log = LoggerFactory.getLogger(UomMappingService.class);
    private static final long TTL_SECONDS = 60;

    private final UomMappingRepository repository;
    private final Cache<UomMappingId, String> cache;
    private final Map<UomMappingId, String> lastKnown = new ConcurrentHashMap<>();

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
        String canonicalUnit = cache.get(id, this::load);
        if (canonicalUnit == null) {
            throw UnmappableOrderException.forField(field, sourceUnit, null);
        }
        return canonicalUnit;
    }

    private String load(UomMappingId id) {
        try {
            String canonicalUnit = repository.findById(id).map(UomMapping::getCanonicalUnit).orElse(null);
            if (canonicalUnit != null) {
                lastKnown.put(id, canonicalUnit);
            }
            return canonicalUnit;
        } catch (DataAccessException | TransactionException ex) {
            String canonicalUnit = lastKnown.get(id);
            if (canonicalUnit == null) {
                throw ex;   // never read since start-up: we cannot guess
            }
            log.warn("Database unavailable, using the last known unit for {}", id, ex);
            return canonicalUnit;
        }
    }
}

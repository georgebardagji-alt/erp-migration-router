package com.bardaghji.erpmigration.adapter.mapping;

import com.bardaghji.erpmigration.adapter.domain.UnmappableOrderException;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingId;
import com.bardaghji.erpmigration.adapter.persistence.UomMappingRepository;
import com.bardaghji.erpmigration.contract.ErpSystem;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.CannotCreateTransactionException;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UomMappingServiceTest {

    private static final UomMappingId S4_ST = new UomMappingId(ErpSystem.S4, "ST");

    private final AtomicLong clock = new AtomicLong();   // nanoseconds, moved by hand
    private final UomMappingRepository repository = mock(UomMappingRepository.class);
    private final UomMappingService service = new UomMappingService(repository, clock::get);

    @Test
    void readsTheTableOnlyOnceWithin60Seconds() {
        UomTestData.row(repository, ErpSystem.S4, "ST", "EA");

        assertThat(toCanonical("ST")).isEqualTo("EA");
        clock.addAndGet(Duration.ofSeconds(59).toNanos());
        assertThat(toCanonical("ST")).isEqualTo("EA");

        verify(repository, times(1)).findById(S4_ST);
    }

    @Test
    void seesAChangedRowAfter60Seconds() {
        UomTestData.row(repository, ErpSystem.S4, "ST", "EA");
        toCanonical("ST");

        UomTestData.row(repository, ErpSystem.S4, "ST", "PAL");
        clock.addAndGet(Duration.ofSeconds(61).toNanos());

        assertThat(toCanonical("ST")).isEqualTo("PAL");
    }

    @Test
    void seesANewRowImmediately_becauseUnknownUnitsAreNotCached() {
        assertThatThrownBy(() -> toCanonical("KAR"))
                .isInstanceOf(UnmappableOrderException.class)
                .hasMessageContaining("RequestedQuantityUnit")
                .hasMessageContaining("KAR");

        UomTestData.row(repository, ErpSystem.S4, "KAR", "CT");

        assertThat(toCanonical("KAR")).isEqualTo("CT");
    }

    @Test
    void usesTheLastKnownUnit_whenTheDatabaseIsDown() {
        UomTestData.row(repository, ErpSystem.S4, "ST", "EA");
        toCanonical("ST");

        when(repository.findById(any())).thenThrow(new CannotCreateTransactionException("no connection"));
        clock.addAndGet(Duration.ofSeconds(61).toNanos());

        assertThat(toCanonical("ST")).isEqualTo("EA");
    }

    @Test
    void failsWhenTheDatabaseIsDownAndTheUnitWasNeverRead() {
        when(repository.findById(any())).thenThrow(new CannotCreateTransactionException("no connection"));

        assertThatThrownBy(() -> toCanonical("ST")).isInstanceOf(CannotCreateTransactionException.class);
    }

    private String toCanonical(String unit) {
        return service.toCanonical(ErpSystem.S4, "RequestedQuantityUnit", unit);
    }
}

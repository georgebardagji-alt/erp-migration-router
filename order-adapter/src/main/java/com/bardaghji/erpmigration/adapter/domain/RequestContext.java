package com.bardaghji.erpmigration.adapter.domain;

import com.bardaghji.erpmigration.contract.CallMode;
import com.bardaghji.erpmigration.contract.ErpSystem;
import com.bardaghji.erpmigration.contract.MigrationPhase;

import java.util.regex.Pattern;

public record RequestContext(String correlationId, String warehouseCode, String orderId,
                             MigrationPhase phase, CallMode mode, String clientId) {

    private static final Pattern CORRELATION_ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern WAREHOUSE_CODE = Pattern.compile("[A-Z0-9]{4}");
    private static final Pattern ORDER_ID = Pattern.compile("[0-9]{1,10}");

    public static RequestContext from(String correlationId, String phase, String mode, String clientId,
                                      String warehouseCode, String orderId, ErpSystem self) {
        // 1. Formats
        requireMatch(CORRELATION_ID, correlationId, "X-Correlation-Id must be 32 lowercase hex characters");
        requireMatch(WAREHOUSE_CODE, warehouseCode, "Warehouse code must be 4 uppercase letters or digits");
        requireMatch(ORDER_ID, orderId, "Order ID must be 1 to 10 digits");

        // 2. Strings to enums
        MigrationPhase parsedPhase = parseEnum(MigrationPhase.class, phase, "X-Migration-Phase");
        CallMode parsedMode = parseEnum(CallMode.class, mode, "X-Call-Mode");

        // 3. Impossible combinations
        if (parsedMode == CallMode.SHADOW && self == ErpSystem.ECC) {
            throw new InvalidRequestContextException("The ECC adapter does not accept SHADOW calls");
        }
        if (parsedMode == CallMode.SHADOW && parsedPhase != MigrationPhase.SHADOW) {
            throw new InvalidRequestContextException("SHADOW mode requires the SHADOW migration phase");
        }

        return new RequestContext(correlationId, warehouseCode, orderId, parsedPhase, parsedMode, clientId);
    }

    private static void requireMatch(Pattern pattern, String value, String message) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw new InvalidRequestContextException(message);
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String header) {
        if (value == null) {
            throw new InvalidRequestContextException(header + " is required");
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestContextException(header + " has an unknown value");
        }
    }
}
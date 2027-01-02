package com.bardaghji.erpmigration.reconciliation.engine;

import java.time.Instant;

/**
 * The two calls made for one WMS request.
 *
 * @param shadow null if no shadow call was recorded
 */
public record CallPair(String correlationId, String warehouseCode, String orderId, Instant recordedAt,
                       ErpCallView primary, ErpCallView shadow) {
}

package com.bardaghji.erpmigration.mocks4;

public enum DiscrepancyScenario {
    NONE, WRONG_TOTAL, MISSING_LINE;

    public static DiscrepancyScenario forOrderId(long n, int lineCount, boolean enabled) {
        if (!enabled) {
            return NONE;
        }
        return switch ((int) (n % 10)) {
            case 7 -> WRONG_TOTAL;
            case 8 -> lineCount >= 2 ? MISSING_LINE : NONE;
            default -> NONE;
        };
    }
}

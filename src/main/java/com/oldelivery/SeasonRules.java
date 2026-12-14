package com.oldelivery;

final class SeasonRules {
    private SeasonRules() { }

    static boolean shouldAutoRenew(boolean seasonEnabled, boolean autoRenew, boolean unlimited, boolean deliveryEnabled) {
        return seasonEnabled && autoRenew && !unlimited && deliveryEnabled;
    }
}

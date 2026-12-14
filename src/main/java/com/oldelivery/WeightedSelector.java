package com.oldelivery;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

final class WeightedSelector {
    private WeightedSelector() { }

    static <T> T select(Map<T, Integer> weights) {
        long total = total(weights);
        return total <= 0 ? null : select(weights, ThreadLocalRandom.current().nextLong(total));
    }

    static <T> T select(Map<T, Integer> weights, long ticket) {
        long total = total(weights);
        if (total <= 0) return null;
        long cursor = Math.floorMod(ticket, total);
        T fallback = null;
        for (Map.Entry<T, Integer> entry : weights.entrySet()) {
            Integer weight = entry.getValue();
            if (weight == null || weight <= 0) continue;
            fallback = entry.getKey();
            if (cursor < weight) return entry.getKey();
            cursor -= weight;
        }
        return fallback;
    }

    private static <T> long total(Map<T, Integer> weights) {
        if (weights == null || weights.isEmpty()) return 0;
        long total = 0;
        for (Integer weight : weights.values()) if (weight != null && weight > 0) total += weight;
        return total;
    }
}

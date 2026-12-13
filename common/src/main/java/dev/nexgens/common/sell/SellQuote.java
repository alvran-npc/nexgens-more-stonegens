package dev.nexgens.common.sell;

import java.math.BigDecimal;
import java.util.Map;

/** Immutable result of valuing one or more inventory stacks. */
public record SellQuote(long totalMinorUnits, int totalItems, BigDecimal effectiveMultiplier,
                        Map<String, Integer> soldItemCounts) {
    public SellQuote {
        if (totalMinorUnits <= 0) throw new IllegalArgumentException("totalMinorUnits must be positive");
        if (totalItems <= 0) throw new IllegalArgumentException("totalItems must be positive");
        soldItemCounts = Map.copyOf(soldItemCounts);
    }
}

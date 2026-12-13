package dev.nexgens.common.sell;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Loader-neutral pricing and multiplier calculation. */
public final class SellEngine {
    private SellEngine() { }

    public static Optional<SellQuote> quote(Map<String, Integer> itemCounts, UUID playerId, String dimension,
                                            SellPriceTable prices, SellSettings settings,
                                            SellMultiplierService multipliers) {
        if (!settings.enabled() || itemCounts == null || itemCounts.isEmpty()) return Optional.empty();
        BigDecimal baseTotal = BigDecimal.ZERO;
        int totalItems = 0;
        Map<String, Integer> accepted = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : itemCounts.entrySet()) {
            String itemId = entry.getKey();
            Integer count = entry.getValue();
            if (count == null || count <= 0) continue;
            long unitPrice = prices.unitPrice(itemId);
            if (unitPrice <= 0) continue;
            try {
                totalItems = Math.addExact(totalItems, count);
            } catch (ArithmeticException exception) {
                return Optional.empty();
            }
            baseTotal = baseTotal.add(BigDecimal.valueOf(unitPrice).multiply(BigDecimal.valueOf(count)));
            accepted.put(itemId, count);
        }
        if (accepted.isEmpty()) return Optional.empty();
        BigDecimal multiplier = multipliers.effectiveMultiplier(playerId, dimension, settings.multiplierCap());
        try {
            long total = baseTotal.multiply(multiplier).setScale(0, RoundingMode.DOWN).longValueExact();
            if (total <= 0) return Optional.empty();
            return Optional.of(new SellQuote(total, totalItems, multiplier, accepted));
        } catch (ArithmeticException exception) {
            return Optional.empty();
        }
    }
}

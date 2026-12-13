package dev.nexgens.common.sell;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Immutable item-ID to unit-price table. Prices use the economy's integer minor units. */
public final class SellPriceTable {
    private final Map<String, Long> unitPrices;

    public SellPriceTable(Map<String, Long> unitPrices) {
        Objects.requireNonNull(unitPrices, "unitPrices");
        Map<String, Long> copy = new LinkedHashMap<>();
        unitPrices.forEach((id, price) -> {
            if (id == null || !SellPriceTable.isValidItemId(id)) {
                throw new IllegalArgumentException("Invalid item ID: " + id);
            }
            if (price == null || price < 0) throw new IllegalArgumentException("Price cannot be negative: " + id);
            copy.put(id, price);
        });
        this.unitPrices = Collections.unmodifiableMap(copy);
    }

    public long unitPrice(String itemId) {
        if (itemId == null) return 0L;
        return unitPrices.getOrDefault(itemId, 0L);
    }

    public boolean contains(String itemId) {
        return unitPrices.containsKey(itemId);
    }

    public Map<String, Long> entries() {
        return unitPrices;
    }

    public SellPriceTable retaining(java.util.function.Predicate<String> predicate) {
        Map<String, Long> result = new LinkedHashMap<>();
        unitPrices.forEach((id, price) -> {
            if (predicate.test(id)) result.put(id, price);
        });
        return new SellPriceTable(result);
    }

    public static boolean isValidItemId(String value) {
        return value != null && value.matches("[a-z0-9_.-]+:[a-z0-9/._-]+");
    }
}

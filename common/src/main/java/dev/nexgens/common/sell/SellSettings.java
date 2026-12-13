package dev.nexgens.common.sell;

import java.math.BigDecimal;
import java.util.Objects;

/** Validated settings for the sell module. */
public record SellSettings(
        boolean enabled,
        BigDecimal multiplierCap,
        boolean chatFeedback,
        boolean actionBarFeedback,
        boolean titleFeedback,
        boolean soundFeedback
) {
    public SellSettings {
        Objects.requireNonNull(multiplierCap, "multiplierCap");
        if (multiplierCap.compareTo(BigDecimal.ONE) < 0 || multiplierCap.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException("multiplierCap must be between 1 and 1000");
        }
    }

    public static SellSettings defaults() {
        return new SellSettings(true, new BigDecimal("10.0"), true, true, false, true);
    }
}

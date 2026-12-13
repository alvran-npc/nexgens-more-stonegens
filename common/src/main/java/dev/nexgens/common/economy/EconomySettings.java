package dev.nexgens.common.economy;

/** Validated settings for the NexGens economy module. Balances use integer minor units. */
public record EconomySettings(
        boolean enabled,
        String currencySymbol,
        int decimalPlaces,
        char groupingSeparator,
        char decimalSeparator,
        long startingBalanceMinorUnits
) {
    public EconomySettings {
        if (currencySymbol == null || currencySymbol.isBlank()) {
            throw new IllegalArgumentException("currencySymbol cannot be blank");
        }
        if (decimalPlaces < 0 || decimalPlaces > 4) {
            throw new IllegalArgumentException("decimalPlaces must be between 0 and 4");
        }
        if (groupingSeparator == decimalSeparator) {
            throw new IllegalArgumentException("Grouping and decimal separators must differ");
        }
        if (startingBalanceMinorUnits < 0) {
            throw new IllegalArgumentException("startingBalanceMinorUnits cannot be negative");
        }
    }

    public static EconomySettings defaults() {
        return new EconomySettings(true, "$", 2, ',', '.', 1_000L);
    }
}

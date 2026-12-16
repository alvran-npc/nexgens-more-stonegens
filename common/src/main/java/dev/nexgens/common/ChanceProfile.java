package dev.nexgens.common;

/** Configurable level-to-ore chance curve. All chance values are percentages. */
public record ChanceProfile(double baseChance, double chancePerLevel, double maxChance) {
    public ChanceProfile {
        validatePercent(baseChance, "baseChance");
        validatePercent(chancePerLevel, "chancePerLevel");
        validatePercent(maxChance, "maxChance");
    }

    private static void validatePercent(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0D || value > 100.0D) {
            throw new IllegalArgumentException(name + " must be between 0 and 100");
        }
    }

    public double chanceAtLevel(int level) {
        int safeLevel = Math.max(0, level);
        return Math.min(maxChance, baseChance + safeLevel * chancePerLevel);
    }
}

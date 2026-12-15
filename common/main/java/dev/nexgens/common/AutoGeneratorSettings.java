package dev.nexgens.common;

/** Validated settings for the portable Auto Cobble Nether Gens block. */
public record AutoGeneratorSettings(
        boolean enabled,
        int intervalTicks,
        OutputMode outputMode,
        int fortuneLevel,
        OwnerOfflineFallback ownerOfflineFallback,
        AccessMode accessMode
) {
    public AutoGeneratorSettings {
        if (intervalTicks < 1 || intervalTicks > 72_000) {
            throw new IllegalArgumentException("intervalTicks must be between 1 and 72000");
        }
        if (fortuneLevel < 0 || fortuneLevel > 10) {
            throw new IllegalArgumentException("fortuneLevel must be between 0 and 10");
        }
        if (outputMode == null || ownerOfflineFallback == null || accessMode == null) {
            throw new IllegalArgumentException("Auto generator settings cannot contain null values");
        }
    }

    public static AutoGeneratorSettings defaults() {
        return new AutoGeneratorSettings(true, 20, OutputMode.BLOCK, 0,
                OwnerOfflineFallback.NEAREST_PLAYER, AccessMode.OWNER_ONLY);
    }

    public enum OutputMode { BLOCK, LOOT }
    public enum OwnerOfflineFallback { NEAREST_PLAYER, LEVEL_ZERO }
    public enum AccessMode { OWNER_ONLY, EVERYONE }
}

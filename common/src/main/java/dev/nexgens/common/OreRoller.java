package dev.nexgens.common;

import java.util.List;
import java.util.Optional;

/** Pure, loader-independent chance and weighted-selection logic. */
public final class OreRoller {
    private OreRoller() { }

    /**
     * Rolls the level chance and then selects an eligible weighted entry.
     * Random values must be in the half-open interval [0, 1).
     */
    public static Optional<OreEntry> roll(
            GeneratorKind kind,
            int playerLevel,
            ChanceProfile profile,
            List<OreEntry> entries,
            double chanceRandom,
            double weightRandom
    ) {
        requireUnitRandom(chanceRandom, "chanceRandom");
        requireUnitRandom(weightRandom, "weightRandom");

        if (chanceRandom * 100.0D >= profile.chanceAtLevel(playerLevel)) {
            return Optional.empty();
        }
        return selectEligible(kind, playerLevel, entries, weightRandom);
    }

    /** Weighted selection helper, useful to test and preview tables without a chance roll. */
    public static Optional<OreEntry> selectEligible(
            GeneratorKind kind,
            int playerLevel,
            List<OreEntry> entries,
            double weightRandom
    ) {
        requireUnitRandom(weightRandom, "weightRandom");
        int safeLevel = Math.max(0, playerLevel);
        double totalWeight = 0.0D;
        for (OreEntry entry : entries) {
            if (isEligible(kind, safeLevel, entry)) {
                totalWeight += entry.weight();
            }
        }

        if (!Double.isFinite(totalWeight) || totalWeight <= 0.0D) {
            return Optional.empty();
        }

        double cursor = weightRandom * totalWeight;
        OreEntry lastEligible = null;
        for (OreEntry entry : entries) {
            if (!isEligible(kind, safeLevel, entry)) {
                continue;
            }
            lastEligible = entry;
            cursor -= entry.weight();
            if (cursor < 0.0D) {
                return Optional.of(entry);
            }
        }
        return Optional.ofNullable(lastEligible);
    }


    private static boolean isEligible(GeneratorKind kind, int level, OreEntry entry) {
        return entry != null
                && entry.minLevel() <= level
                && !(kind == GeneratorKind.OVERWORLD && entry.isAncientDebris());
    }

    private static void requireUnitRandom(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0D || value >= 1.0D) {
            throw new IllegalArgumentException(name + " must be in [0, 1)");
        }
    }
}

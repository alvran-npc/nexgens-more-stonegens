package dev.nexgens.common;

import java.util.List;

/** Immutable snapshot of the shared generator configuration. */
public record GeneratorSettings(
        boolean overworldEnabled,
        boolean netherEnabled,
        double playerSearchRadius,
        boolean useDeepslateVariants,
        ChanceProfile overworldChance,
        ChanceProfile netherChance,
        List<OreEntry> overworldOres,
        List<OreEntry> netherOres
) {
    public GeneratorSettings {
        if (!Double.isFinite(playerSearchRadius) || playerSearchRadius < 1.0D || playerSearchRadius > 128.0D) {
            throw new IllegalArgumentException("playerSearchRadius must be between 1 and 128");
        }
        overworldOres = List.copyOf(overworldOres);
        netherOres = List.copyOf(netherOres);
    }

    public static GeneratorSettings defaults() {
        return new GeneratorSettings(
                true,
                true,
                16.0D,
                true,
                DefaultOreTables.DEFAULT_CHANCE,
                DefaultOreTables.DEFAULT_CHANCE,
                DefaultOreTables.OVERWORLD,
                DefaultOreTables.NETHER
        );
    }
}

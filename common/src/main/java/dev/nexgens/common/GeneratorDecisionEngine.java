package dev.nexgens.common;

import java.util.List;
import java.util.Optional;

/** The single shared decision path used by both Fabric and NeoForge adapters. */
public final class GeneratorDecisionEngine {
    private GeneratorDecisionEngine() { }

    public static Optional<OreEntry> chooseOre(
            GeneratorKind kind,
            int playerLevel,
            GeneratorSettings settings,
            double chanceRandom,
            double weightRandom
    ) {
        if (kind == GeneratorKind.OVERWORLD && !settings.overworldEnabled()) return Optional.empty();
        if (kind == GeneratorKind.NETHER && !settings.netherEnabled()) return Optional.empty();

        ChanceProfile chance = kind == GeneratorKind.OVERWORLD
                ? settings.overworldChance()
                : settings.netherChance();
        List<OreEntry> table = kind == GeneratorKind.OVERWORLD
                ? settings.overworldOres()
                : settings.netherOres();

        return OreRoller.roll(kind, playerLevel, chance, table, chanceRandom, weightRandom);
    }
}

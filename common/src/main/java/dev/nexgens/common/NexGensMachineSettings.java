package dev.nexgens.common;

import java.util.Set;

/** Validated power, durability, overheating and Smart Spawner settings. */
public record NexGensMachineSettings(
        boolean powerRequired,
        int powerPerCycle,
        int powerMultiplier,
        int maxLinkDistance,
        int maxGeneratorsPerCore,
        int maxGeneratorDurability,
        String generatorRepairItem,
        double heatPerCycle,
        double maxHeat,
        int overheatTicks,
        double idleCoolingPerTick,
        boolean overheatLegacy,
        boolean overheatNetherite,
        int smartSpawnerCycleTicks,
        int smartSpawnerMinKills,
        int smartSpawnerMaxKills,
        int smartSpawnerMaxLootRolls,
        int smartSpawnerMaxStack,
        int smartSpawnerStoragePages,
        int smartSpawnerMaxExperience,
        boolean smartSpawnerSimulatePlayerKill,
        int smartSpawnerLootingLevel,
        boolean smartSpawnerAllowAutomationExtract,
        String smartSpawnerDropContentsMode,
        Set<String> smartSpawnerMobBlacklist
) {
    public NexGensMachineSettings {
        if (powerPerCycle < 1 || powerMultiplier < 1 || maxLinkDistance < 1 || maxGeneratorsPerCore < 1)
            throw new IllegalArgumentException("Invalid Power Core settings");
        if (maxGeneratorDurability < 1 || generatorRepairItem == null || generatorRepairItem.isBlank())
            throw new IllegalArgumentException("Invalid generator durability settings");
        if (!Double.isFinite(heatPerCycle) || heatPerCycle < 0 || !Double.isFinite(maxHeat) || maxHeat < 1
                || overheatTicks < 1 || !Double.isFinite(idleCoolingPerTick) || idleCoolingPerTick < 0)
            throw new IllegalArgumentException("Invalid generator heat settings");
        if (smartSpawnerCycleTicks < 1 || smartSpawnerMinKills < 1
                || smartSpawnerMaxKills < smartSpawnerMinKills || smartSpawnerMaxLootRolls < 1
                || smartSpawnerMaxStack < 1 || smartSpawnerStoragePages < 1
                || smartSpawnerMaxExperience < 1 || smartSpawnerLootingLevel < 0 || smartSpawnerLootingLevel > 10)
            throw new IllegalArgumentException("Invalid Smart Spawner settings");
        if (!"KEEP_IN_ITEM".equals(smartSpawnerDropContentsMode)
                && !"SPILL".equals(smartSpawnerDropContentsMode))
            throw new IllegalArgumentException("Invalid Smart Spawner drop contents mode");
        smartSpawnerMobBlacklist = Set.copyOf(smartSpawnerMobBlacklist == null ? Set.of() : smartSpawnerMobBlacklist);
    }

    public static NexGensMachineSettings defaults() {
        return new NexGensMachineSettings(true, 20, 1, 32, 8, 10_000,
                "nexgens:auto_cobble_nether_gens", 1.0, 100.0, 200, 0.1,
                true, true, 400, 1, 4, 64, 1000, 2, 100_000,
                true, 0, true, "KEEP_IN_ITEM",
                Set.of("minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:player"));
    }
}

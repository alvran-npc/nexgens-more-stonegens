package dev.nexgens.common;

import java.util.List;

/** Original defaults for the vanilla fluid generators. */
public final class DefaultOreTables {
    private DefaultOreTables() { }

    public static final ChanceProfile DEFAULT_CHANCE = new ChanceProfile(0.0D, 0.3D, 30.0D);

    public static final List<OreEntry> OVERWORLD = List.of(
            new OreEntry("minecraft:coal_ore", 0, 40.0D),
            new OreEntry("minecraft:copper_ore", 5, 25.0D),
            new OreEntry("minecraft:iron_ore", 10, 22.0D),
            new OreEntry("minecraft:lapis_ore", 15, 8.0D),
            new OreEntry("minecraft:redstone_ore", 15, 8.0D),
            new OreEntry("minecraft:gold_ore", 20, 8.0D),
            new OreEntry("minecraft:diamond_ore", 30, 3.0D),
            new OreEntry("minecraft:emerald_ore", 40, 1.5D)
    );

    public static final List<OreEntry> NETHER = List.of(
            new OreEntry("minecraft:nether_quartz_ore", 0, 50.0D),
            new OreEntry("minecraft:nether_gold_ore", 10, 30.0D),
            new OreEntry("minecraft:ancient_debris", 50, 0.8D)
    );
}

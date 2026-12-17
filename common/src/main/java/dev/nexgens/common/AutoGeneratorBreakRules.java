package dev.nexgens.common;

/** Break-tool policy for the legacy Auto Cobble Nether Gens block. */
public final class AutoGeneratorBreakRules {
    private AutoGeneratorBreakRules() { }

    public static boolean canBreakWith(String itemId) {
        return "minecraft:iron_pickaxe".equals(itemId)
                || "minecraft:diamond_pickaxe".equals(itemId)
                || "minecraft:netherite_pickaxe".equals(itemId);
    }
}

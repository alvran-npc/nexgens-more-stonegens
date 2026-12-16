package dev.nexgens.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AutoGeneratorBreakRulesTest {
    @Test
    void permitsIronAndHigherPickaxes() {
        assertTrue(AutoGeneratorBreakRules.canBreakWith("minecraft:iron_pickaxe"));
        assertTrue(AutoGeneratorBreakRules.canBreakWith("minecraft:diamond_pickaxe"));
        assertTrue(AutoGeneratorBreakRules.canBreakWith("minecraft:netherite_pickaxe"));
    }

    @Test
    void rejectsLowerTiersAndNonPickaxes() {
        assertFalse(AutoGeneratorBreakRules.canBreakWith("minecraft:wooden_pickaxe"));
        assertFalse(AutoGeneratorBreakRules.canBreakWith("minecraft:stone_pickaxe"));
        assertFalse(AutoGeneratorBreakRules.canBreakWith("minecraft:golden_pickaxe"));
        assertFalse(AutoGeneratorBreakRules.canBreakWith("minecraft:iron_axe"));
        assertFalse(AutoGeneratorBreakRules.canBreakWith("minecraft:air"));
    }
}

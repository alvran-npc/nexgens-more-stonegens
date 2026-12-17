package dev.nexgens.common;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OreRollerTest {
    @Test
    void defaultChanceScalesWithLevelAndCapsAtThirtyPercent() {
        ChanceProfile profile = DefaultOreTables.DEFAULT_CHANCE;
        assertEquals(0.0D, profile.chanceAtLevel(0), 0.0001D);
        assertEquals(3.0D, profile.chanceAtLevel(10), 0.0001D);
        assertEquals(30.0D, profile.chanceAtLevel(100), 0.0001D);
    }

    @Test
    void overworldNeverSelectsAncientDebrisEvenWhenConfigured() {
        List<OreEntry> entries = List.of(
                new OreEntry("minecraft:ancient_debris", 0, 100.0D),
                new OreEntry("minecraft:coal_ore", 0, 1.0D)
        );
        var selected = OreRoller.selectEligible(GeneratorKind.OVERWORLD, 100, entries, 0.99D);
        assertTrue(selected.isPresent());
        assertEquals("minecraft:coal_ore", selected.orElseThrow().blockId());
    }

    @Test
    void minLevelFiltersCandidatesBeforeWeighting() {
        List<OreEntry> entries = List.of(
                new OreEntry("minecraft:coal_ore", 0, 1.0D),
                new OreEntry("minecraft:diamond_ore", 30, 99.0D)
        );
        var selected = OreRoller.selectEligible(GeneratorKind.OVERWORLD, 29, entries, 0.99D);
        assertEquals("minecraft:coal_ore", selected.orElseThrow().blockId());
    }

    @Test
    void failedChanceRollReturnsNoOre() {
        assertTrue(OreRoller.roll(GeneratorKind.NETHER, 100, new ChanceProfile(0, 0.3, 30),
                DefaultOreTables.NETHER, 0.99D, 0.0D).isEmpty());
    }

    @Test
    void netherCanSelectAncientDebrisAtRequiredLevel() {
        List<OreEntry> debrisOnly = List.of(new OreEntry("minecraft:ancient_debris", 50, 1.0D));
        assertEquals("minecraft:ancient_debris",
                OreRoller.selectEligible(GeneratorKind.NETHER, 50, debrisOnly, 0.5D).orElseThrow().blockId());
    }

    @Test
    void sharedDecisionEngineHonorsModuleToggles() {
        GeneratorSettings defaults = GeneratorSettings.defaults();
        GeneratorSettings disabled = new GeneratorSettings(
                false, true, defaults.playerSearchRadius(), defaults.useDeepslateVariants(),
                defaults.overworldChance(), defaults.netherChance(), defaults.overworldOres(), defaults.netherOres()
        );
        assertTrue(GeneratorDecisionEngine.chooseOre(GeneratorKind.OVERWORLD, 100, disabled, 0.0D, 0.0D).isEmpty());
        assertTrue(GeneratorDecisionEngine.chooseOre(GeneratorKind.NETHER, 100, disabled, 0.0D, 0.0D).isPresent());
    }

    @Test
    void configLoaderRemovesAncientDebrisFromOverworldButKeepsItInNether() throws Exception {
        var directory = java.nio.file.Files.createTempDirectory("nexgens-ore-guard");
        GeneratorConfigLoader.load(directory, ignored -> { });
        var file = directory.resolve("nexgens/generator.properties");
        String text = java.nio.file.Files.readString(file);
        text = text.replace(
                "overworld.ores=minecraft:coal_ore|0|40;minecraft:copper_ore|5|25;minecraft:iron_ore|10|22;minecraft:lapis_ore|15|8;minecraft:redstone_ore|15|8;minecraft:gold_ore|20|8;minecraft:diamond_ore|30|3;minecraft:emerald_ore|40|1.5",
                "overworld.ores=minecraft:ancient_debris|0|100;minecraft:coal_ore|0|40");
        java.nio.file.Files.writeString(file, text);

        GeneratorSettings loaded = GeneratorConfigLoader.load(directory, ignored -> { });
        assertTrue(loaded.overworldOres().stream().noneMatch(OreEntry::isAncientDebris));
        assertTrue(loaded.netherOres().stream().anyMatch(OreEntry::isAncientDebris));
    }

    @Test
    void weightedNetherTableMakesAncientDebrisEligibleAtLevelFiftyOnly() {
        List<OreEntry> debris = List.of(new OreEntry("minecraft:ancient_debris", 50, 1.0D));
        assertTrue(OreRoller.selectEligible(GeneratorKind.NETHER, 49, debris, 0.5D).isEmpty());
        assertTrue(OreRoller.selectEligible(GeneratorKind.NETHER, 50, debris, 0.5D).isPresent());
    }

    @Test
    void invalidConfigFallsBackWithoutThrowing() throws Exception {
        var directory = java.nio.file.Files.createTempDirectory("nexgens-invalid-config");
        var warnings = new java.util.ArrayList<String>();
        GeneratorConfigLoader.load(directory, warnings::add);
        var file = directory.resolve("nexgens/generator.properties");
        String oldText = java.nio.file.Files.readString(file);
        java.nio.file.Files.writeString(file, oldText.replace("player-search-radius=16", "player-search-radius=999"));
        GeneratorSettings loaded = GeneratorConfigLoader.load(directory, warnings::add);
        assertEquals(16.0D, loaded.playerSearchRadius(), 0.0001D);
        assertFalse(warnings.isEmpty());
    }
}

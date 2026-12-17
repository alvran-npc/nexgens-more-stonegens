package dev.nexgens.common;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.*;

class AutoGeneratorTypeTest {
    @Test
    void registersAllTenSpecializedGeneratorTypes() {
        assertEquals(10, java.util.Arrays.stream(AutoGeneratorType.values()).filter(AutoGeneratorType::isSpecialized).count());
    }

    @Test
    void stoneGeneratorUsesTheRequestedStonePool() {
        Set<String> expected = Set.of("minecraft:stone", "minecraft:cobblestone", "minecraft:granite",
                "minecraft:andesite", "minecraft:diorite", "minecraft:cobbled_deepslate", "minecraft:deepslate");
        assertEquals(expected, ids(AutoGeneratorType.STONE));
    }

    @Test
    void netheriteGeneratorProducesAncientDebrisAndNetheriteScrapOnly() {
        assertEquals(Set.of("minecraft:ancient_debris", "minecraft:netherite_scrap"), ids(AutoGeneratorType.NETHERITE));
    }

    @Test
    void legacyAutoCobbleNetherGeneratorRemainsASeparateSelectableType() {
        assertEquals("auto_cobble_nether_gens", AutoGeneratorType.LEGACY.registryId());
        assertFalse(AutoGeneratorType.LEGACY.isSpecialized());
        assertTrue(AutoGeneratorType.LEGACY.drops().isEmpty());
    }

    @Test
    void resourceGeneratorsProduceTheirRequestedItems() {
        assertEquals(Set.of("minecraft:coal"), ids(AutoGeneratorType.COAL));
        assertEquals(Set.of("minecraft:raw_iron", "minecraft:iron_nugget"), ids(AutoGeneratorType.IRON));
        assertEquals(Set.of("minecraft:raw_copper"), ids(AutoGeneratorType.COPPER));
        assertEquals(Set.of("minecraft:raw_gold", "minecraft:gold_nugget"), ids(AutoGeneratorType.GOLD));
        assertEquals(Set.of("minecraft:diamond"), ids(AutoGeneratorType.DIAMOND));
        assertEquals(Set.of("minecraft:emerald"), ids(AutoGeneratorType.EMERALD));
        assertEquals(Set.of("minecraft:lapis_lazuli"), ids(AutoGeneratorType.LAPIS));
        assertEquals(Set.of("minecraft:amethyst_shard"), ids(AutoGeneratorType.AMETHYST));
    }

    @Test
    void specializedProductionIntervalsIncreaseWithResourceRarity() {
        AutoGeneratorType[] rarityOrder = {
                AutoGeneratorType.STONE,
                AutoGeneratorType.COAL,
                AutoGeneratorType.COPPER,
                AutoGeneratorType.IRON,
                AutoGeneratorType.LAPIS,
                AutoGeneratorType.GOLD,
                AutoGeneratorType.AMETHYST,
                AutoGeneratorType.DIAMOND,
                AutoGeneratorType.EMERALD,
                AutoGeneratorType.NETHERITE
        };
        int previous = 0;
        for (AutoGeneratorType type : rarityOrder) {
            assertTrue(type.productionIntervalTicks() > previous,
                    () -> type.displayName() + " must take longer than the previous rarity tier");
            assertEquals(0, type.productionIntervalTicks() % 20,
                    "Production intervals should use whole seconds");
            previous = type.productionIntervalTicks();
        }
    }

    @Test
    void specializedProductionIntervalsMatchTheDocumentedDefaultTimes() {
        assertEquals(20, AutoGeneratorType.STONE.productionIntervalTicks());
        assertEquals(40, AutoGeneratorType.COAL.productionIntervalTicks());
        assertEquals(60, AutoGeneratorType.COPPER.productionIntervalTicks());
        assertEquals(80, AutoGeneratorType.IRON.productionIntervalTicks());
        assertEquals(120, AutoGeneratorType.LAPIS.productionIntervalTicks());
        assertEquals(160, AutoGeneratorType.GOLD.productionIntervalTicks());
        assertEquals(200, AutoGeneratorType.AMETHYST.productionIntervalTicks());
        assertEquals(300, AutoGeneratorType.DIAMOND.productionIntervalTicks());
        assertEquals(400, AutoGeneratorType.EMERALD.productionIntervalTicks());
        assertEquals(1200, AutoGeneratorType.NETHERITE.productionIntervalTicks());
    }

    @Test
    void legacyGeneratorLeavesItsIntervalUnderServerConfiguration() {
        assertEquals(0, AutoGeneratorType.LEGACY.productionIntervalTicks());
        assertFalse(AutoGeneratorType.LEGACY.isSpecialized());
    }

    @Test
    void chooseDropAlwaysReturnsAnEligibleDrop() {
        RandomGenerator random = RandomGenerator.getDefault();
        for (AutoGeneratorType type : AutoGeneratorType.values()) {
            if (!type.isSpecialized()) continue;
            for (int i = 0; i < 200; i++) {
                GeneratorDrop result = type.chooseDrop(random);
                assertNotNull(result);
                assertTrue(type.drops().contains(result));
            }
        }
    }

    private static Set<String> ids(AutoGeneratorType type) {
        return type.drops().stream().map(GeneratorDrop::itemId).collect(java.util.stream.Collectors.toSet());
    }
}

package dev.nexgens.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceDropResolverTest {
    @Test
    void mapsOverworldOresToResources() {
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:coal", 1),
                ResourceDropResolver.resolve("minecraft:coal_ore").orElseThrow());
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:raw_iron", 1),
                ResourceDropResolver.resolve("minecraft:iron_ore").orElseThrow());
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:raw_copper", 1),
                ResourceDropResolver.resolve("minecraft:copper_ore").orElseThrow());
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:raw_gold", 1),
                ResourceDropResolver.resolve("minecraft:gold_ore").orElseThrow());
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:diamond", 1),
                ResourceDropResolver.resolve("minecraft:diamond_ore").orElseThrow());
    }

    @Test
    void mapsDeepslateAndNetherOres() {
        assertEquals("minecraft:raw_iron",
                ResourceDropResolver.resolve("minecraft:deepslate_iron_ore").orElseThrow().itemId());
        assertEquals(new ResourceDropResolver.ResourceDrop("minecraft:gold_nugget", 4),
                ResourceDropResolver.resolve("minecraft:nether_gold_ore").orElseThrow());
        assertEquals("minecraft:ancient_debris",
                ResourceDropResolver.resolve("minecraft:ancient_debris").orElseThrow().itemId());
    }

    @Test
    void doesNotGuessCustomOrUnknownOreDrops() {
        assertTrue(ResourceDropResolver.resolve("example:iron_ore").isEmpty());
        assertTrue(ResourceDropResolver.resolve("minecraft:modded_ore").isEmpty());
        assertTrue(ResourceDropResolver.resolve(null).isEmpty());
    }
}

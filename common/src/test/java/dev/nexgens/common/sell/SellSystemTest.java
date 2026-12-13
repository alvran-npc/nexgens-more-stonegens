package dev.nexgens.common.sell;

import dev.nexgens.common.economy.EconomySettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SellSystemTest {
    @TempDir Path temporaryDirectory;

    @Test
    void appliesPlayerDimensionAndEventMultipliersAndRespectsCap() {
        UUID player = UUID.randomUUID();
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        multipliers.setPlayerMultiplier(player, new BigDecimal("2"));
        multipliers.setDimensionMultiplier("minecraft:the_nether", new BigDecimal("1.5"));
        multipliers.setEventMultiplier("double_sell", new BigDecimal("2"));

        SellQuote quote = SellEngine.quote(Map.of("minecraft:raw_iron", 4), player,
                "minecraft:the_nether", new SellPriceTable(Map.of("minecraft:raw_iron", 50L)),
                new SellSettings(true, new BigDecimal("10"), true, true, false, true), multipliers).orElseThrow();

        // 4 items × 50 minor units × (2 × 1.5 × 2) = 1,200 minor units.
        assertEquals(1_200L, quote.totalMinorUnits());
        assertEquals(4, quote.totalItems());
        assertEquals(new BigDecimal("6"), quote.effectiveMultiplier());
    }

    @Test
    void capsCombinedMultiplierAtConfiguredMaximum() {
        UUID player = UUID.randomUUID();
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        multipliers.setPlayerMultiplier(player, new BigDecimal("10"));
        multipliers.setDimensionMultiplier("minecraft:overworld", new BigDecimal("10"));
        multipliers.setEventMultiplier("event_a", new BigDecimal("5"));

        SellQuote quote = SellEngine.quote(Map.of("minecraft:diamond", 1), player,
                "minecraft:overworld", new SellPriceTable(Map.of("minecraft:diamond", 100L)),
                new SellSettings(true, new BigDecimal("7.5"), true, true, false, true), multipliers).orElseThrow();

        assertEquals(new BigDecimal("7.5"), quote.effectiveMultiplier());
        assertEquals(750L, quote.totalMinorUnits());
    }

    @Test
    void roundsDownToMinorUnitsAndDoesNotQuoteAZeroPayout() {
        UUID player = UUID.randomUUID();
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        multipliers.setPlayerMultiplier(player, new BigDecimal("0.5"));
        SellPriceTable prices = new SellPriceTable(Map.of("minecraft:coal", 1L));
        SellSettings settings = new SellSettings(true, new BigDecimal("10"), true, true, false, true);

        assertTrue(SellEngine.quote(Map.of("minecraft:coal", 1), player, "minecraft:overworld",
                prices, settings, multipliers).isEmpty());
        SellQuote quote = SellEngine.quote(Map.of("minecraft:coal", 3), player, "minecraft:overworld",
                prices, settings, multipliers).orElseThrow();
        assertEquals(1L, quote.totalMinorUnits());
    }

    @Test
    void ignoresUnknownPricesButKeepsKnownPricedItems() {
        UUID player = UUID.randomUUID();
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        SellQuote quote = SellEngine.quote(Map.of("minecraft:coal", 3, "othermod:unknown", 64), player,
                "minecraft:overworld", new SellPriceTable(Map.of("minecraft:coal", 20L)),
                SellSettings.defaults(), multipliers).orElseThrow();
        assertEquals(60L, quote.totalMinorUnits());
        assertEquals(Map.of("minecraft:coal", 3), quote.soldItemCounts());
    }

    @Test
    void loadsNamespacedItemAndDimensionIdsWithoutPropertiesColonParsing() {
        try {
            Path sellPrices = temporaryDirectory.resolve("nexgens/sell-prices.properties");
            Path dimensions = temporaryDirectory.resolve("nexgens/sell-dimension-multipliers.properties");
            java.nio.file.Files.createDirectories(sellPrices.getParent());
            java.nio.file.Files.writeString(sellPrices, "minecraft:raw_iron=0.75\nexamplemod:crystal=2.50\n");
            java.nio.file.Files.writeString(dimensions, "minecraft:the_nether=1.25\n");
            var loaded = SellConfigLoader.load(temporaryDirectory, EconomySettings.defaults(), () -> { }, message -> fail(message));
            assertEquals(75L, loaded.prices().unitPrice("minecraft:raw_iron"));
            assertEquals(250L, loaded.prices().unitPrice("examplemod:crystal"));
            assertEquals(new BigDecimal("1.25"), loaded.multipliers().effectiveMultiplier(
                    UUID.randomUUID(), "minecraft:the_nether", loaded.settings().multiplierCap()));
        } catch (java.io.IOException exception) {
            fail(exception);
        }
    }

    @Test
    void appliesTheCapAfterAllMultipliersIncludingFractionalOverrides() {
        UUID player = UUID.randomUUID();
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        multipliers.setPlayerMultiplier(player, new BigDecimal("10"));
        multipliers.setDimensionMultiplier("minecraft:the_nether", new BigDecimal("0.5"));
        multipliers.setEventMultiplier("weekend_sale", new BigDecimal("2"));

        assertEquals(new BigDecimal("10"), multipliers.effectiveMultiplier(player,
                "minecraft:the_nether", new BigDecimal("10")));
    }

    @Test
    void activeEventsCanBeRemovedIndependently() {
        SellMultiplierService multipliers = SellMultiplierService.load(temporaryDirectory, () -> { }, message -> fail(message));
        multipliers.setEventMultiplier("sale_weekend", new BigDecimal("2"));
        multipliers.setEventMultiplier("tier_bonus", new BigDecimal("1.5"));
        assertEquals(new BigDecimal("3"), multipliers.effectiveMultiplier(UUID.randomUUID(),
                "minecraft:overworld", new BigDecimal("10")));
        multipliers.clearEventMultiplier("sale_weekend");
        assertEquals(new BigDecimal("1.5"), multipliers.effectiveMultiplier(UUID.randomUUID(),
                "minecraft:overworld", new BigDecimal("10")));
    }

    @Test
    void rejectsMalformedAndNegativePrices() {
        assertThrows(IllegalArgumentException.class, () -> new SellPriceTable(Map.of("raw_iron", 50L)));
        assertThrows(IllegalArgumentException.class, () -> new SellPriceTable(Map.of("minecraft:raw_iron", -1L)));
    }
}

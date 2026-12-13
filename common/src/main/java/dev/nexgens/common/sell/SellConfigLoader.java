package dev.nexgens.common.sell;

import dev.nexgens.common.economy.EconomySettings;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;

/** Loads sell settings, prices, and multiplier overrides from config/nexgens. */
public final class SellConfigLoader {
    private SellConfigLoader() { }

    public static Loaded load(Path configDirectory, EconomySettings economySettings,
                              Runnable serverThreadCheck, Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            warningLogger.accept("Could not create sell config directory: " + exception.getMessage());
        }
        SellSettings settings = loadSettings(directory.resolve("sell.properties"), warningLogger);
        SellPriceTable prices = loadPrices(directory.resolve("sell-prices.properties"), economySettings, warningLogger);
        SellMultiplierService multipliers = SellMultiplierService.load(configDirectory, serverThreadCheck, warningLogger);
        return new Loaded(settings, prices, multipliers);
    }

    private static SellSettings loadSettings(Path file, Consumer<String> warningLogger) {
        Properties properties = read(file, defaultsSettings(), warningLogger);
        SellSettings defaults = SellSettings.defaults();
        boolean enabled = bool(properties, "enabled", defaults.enabled(), warningLogger);
        BigDecimal cap = decimal(properties, "multiplier-cap", defaults.multiplierCap(), BigDecimal.ONE,
                new BigDecimal("1000"), warningLogger);
        return new SellSettings(enabled, cap,
                bool(properties, "feedback.chat", defaults.chatFeedback(), warningLogger),
                bool(properties, "feedback.action-bar", defaults.actionBarFeedback(), warningLogger),
                bool(properties, "feedback.title", defaults.titleFeedback(), warningLogger),
                bool(properties, "feedback.sound", defaults.soundFeedback(), warningLogger));
    }

    private static SellPriceTable loadPrices(Path file, EconomySettings economySettings,
                                             Consumer<String> warningLogger) {
        ensureTextFile(file, defaultsPrices(), warningLogger);
        Map<String, Long> result = new LinkedHashMap<>();
        try {
            int lineNumber = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) continue;
                int separator = trimmed.indexOf('=');
                if (separator <= 0) {
                    warningLogger.accept("Skipping malformed sell price at " + file.getFileName()
                            + ":" + lineNumber + ". Expected item_id=price.");
                    continue;
                }
                String itemId = trimmed.substring(0, separator).trim();
                String rawPrice = trimmed.substring(separator + 1).trim();
                if (!SellPriceTable.isValidItemId(itemId)) {
                    warningLogger.accept("Skipping invalid item ID '" + itemId + "' at "
                            + file.getFileName() + ":" + lineNumber + ".");
                    continue;
                }
                long priceMinorUnits;
                try {
                    BigDecimal amount = new BigDecimal(rawPrice);
                    if (amount.signum() < 0) throw new NumberFormatException("negative price");
                    priceMinorUnits = amount.movePointRight(economySettings.decimalPlaces())
                            .setScale(0, RoundingMode.UNNECESSARY).longValueExact();
                } catch (RuntimeException exception) {
                    warningLogger.accept("Skipping invalid sell price '" + rawPrice + "' for '" + itemId
                            + "' at " + file.getFileName() + ":" + lineNumber
                            + ". Use a non-negative decimal amount with at most "
                            + economySettings.decimalPlaces() + " decimal places.");
                    continue;
                }
                if (result.put(itemId, priceMinorUnits) != null) {
                    warningLogger.accept("Duplicate sell price for '" + itemId + "'; the later value is used.");
                }
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage()
                    + ". No items will be sellable until the price file is corrected.");
        }
        return new SellPriceTable(result);
    }

    private static void ensureTextFile(Path file, String defaults, Consumer<String> warningLogger) {
        try {
            if (Files.notExists(file)) Files.writeString(file, defaults, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            warningLogger.accept("Could not create " + file + ": " + exception.getMessage());
        }
    }

    private static Properties read(Path file, String defaults, Consumer<String> warningLogger) {
        Properties properties = new Properties();
        try {
            if (Files.notExists(file)) Files.writeString(file, defaults, StandardCharsets.UTF_8);
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage() + ". Using safe defaults.");
            try {
                properties.load(new java.io.StringReader(defaults));
            } catch (IOException ignored) { }
        }
        return properties;
    }

    private static boolean bool(Properties properties, String key, boolean fallback, Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        if (raw.trim().equalsIgnoreCase("true")) return true;
        if (raw.trim().equalsIgnoreCase("false")) return false;
        logger.accept("Invalid boolean at " + key + ": '" + raw + "'. Using " + fallback + ".");
        return fallback;
    }

    private static BigDecimal decimal(Properties properties, String key, BigDecimal fallback,
                                      BigDecimal min, BigDecimal max, Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        try {
            BigDecimal value = new BigDecimal(raw.trim());
            if (value.compareTo(min) < 0 || value.compareTo(max) > 0) throw new NumberFormatException("out of range");
            return value.stripTrailingZeros();
        } catch (NumberFormatException exception) {
            logger.accept("Invalid decimal at " + key + ": '" + raw + "'. Using " + fallback + ".");
            return fallback;
        }
    }

    private static String defaultsSettings() {
        return """
                # NexGens sell system settings.
                enabled=true
                # Maximum product of player, dimension and active event multipliers.
                multiplier-cap=10.0
                # Player feedback after a successful sale.
                feedback.chat=true
                feedback.action-bar=true
                feedback.title=false
                feedback.sound=true
                """;
    }

    private static String defaultsPrices() {
        return """
                # Item prices use a period as the decimal marker, independent of display formatting.
                # Keys are registry IDs. Add modded items with their namespace, for example: mymod:my_ore=1.25
                minecraft:cobblestone=0.05
                minecraft:stone=0.08
                minecraft:coal=0.20
                minecraft:raw_copper=0.20
                minecraft:raw_iron=0.50
                minecraft:raw_gold=1.00
                minecraft:copper_ingot=0.35
                minecraft:iron_ingot=0.75
                minecraft:gold_ingot=1.50
                minecraft:lapis_lazuli=0.15
                minecraft:redstone=0.10
                minecraft:quartz=0.30
                minecraft:diamond=10.00
                minecraft:emerald=7.50
                minecraft:ancient_debris=25.00
                minecraft:netherite_scrap=25.00
                """;
    }

    public record Loaded(SellSettings settings, SellPriceTable prices, SellMultiplierService multipliers) { }
}

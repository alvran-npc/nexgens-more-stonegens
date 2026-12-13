package dev.nexgens.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;

/** Loads and validates shared properties without a loader-specific dependency. */
public final class GeneratorConfigLoader {
    private static final String FILE_NAME = "generator.properties";

    private GeneratorConfigLoader() { }

    public static GeneratorSettings load(Path configDirectory, Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        Path file = directory.resolve(FILE_NAME);
        Properties properties = new Properties();

        try {
            Files.createDirectories(directory);
            if (Files.notExists(file)) {
                writeDefaults(file);
            }
            try (InputStream input = Files.newInputStream(file)) {
                properties.load(input);
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage() + ". Using safe defaults.");
            return GeneratorSettings.defaults();
        }

        GeneratorSettings defaults = GeneratorSettings.defaults();
        boolean overworldEnabled = getBoolean(properties, "overworld.enabled", defaults.overworldEnabled(), warningLogger);
        boolean netherEnabled = getBoolean(properties, "nether.enabled", defaults.netherEnabled(), warningLogger);
        double radius = getDouble(properties, "player-search-radius", defaults.playerSearchRadius(), 1.0D, 128.0D, warningLogger);
        boolean deepslate = getBoolean(properties, "use-deepslate-variants", defaults.useDeepslateVariants(), warningLogger);

        ChanceProfile overworldChance = readChance(properties, "overworld", defaults.overworldChance(), warningLogger);
        ChanceProfile netherChance = readChance(properties, "nether", defaults.netherChance(), warningLogger);

        List<OreEntry> overworld = readTable(properties, "overworld.ores", defaults.overworldOres(), GeneratorKind.OVERWORLD, warningLogger);
        List<OreEntry> nether = readTable(properties, "nether.ores", defaults.netherOres(), GeneratorKind.NETHER, warningLogger);

        return new GeneratorSettings(overworldEnabled, netherEnabled, radius, deepslate,
                overworldChance, netherChance, overworld, nether);
    }

    private static ChanceProfile readChance(Properties properties, String prefix, ChanceProfile fallback, Consumer<String> logger) {
        double base = getDouble(properties, prefix + ".base-chance", fallback.baseChance(), 0.0D, 100.0D, logger);
        double perLevel = getDouble(properties, prefix + ".chance-per-level", fallback.chancePerLevel(), 0.0D, 100.0D, logger);
        double maximum = getDouble(properties, prefix + ".max-chance", fallback.maxChance(), 0.0D, 100.0D, logger);
        return new ChanceProfile(base, perLevel, maximum);
    }

    private static List<OreEntry> readTable(
            Properties properties, String key, List<OreEntry> fallback, GeneratorKind kind, Consumer<String> logger
    ) {
        String raw = properties.getProperty(key);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }

        List<OreEntry> entries = new ArrayList<>();
        for (String token : raw.split(";")) {
            String[] parts = token.trim().split("\\|");
            if (parts.length != 3) {
                logger.accept("Invalid ore entry in " + key + ": '" + token + "'. Expected namespace:path|min-level|weight.");
                continue;
            }
            try {
                OreEntry entry = new OreEntry(parts[0], Integer.parseInt(parts[1].trim()), Double.parseDouble(parts[2].trim()));
                if (kind == GeneratorKind.OVERWORLD && entry.isAncientDebris()) {
                    logger.accept("Ignoring Ancient Debris in the overworld ore table. It is blocked by design.");
                    continue;
                }
                entries.add(entry);
            } catch (RuntimeException exception) {
                logger.accept("Skipping invalid ore entry in " + key + ": '" + token + "' (" + exception.getMessage() + ").");
            }
        }
        if (entries.isEmpty()) {
            logger.accept("No valid ore entries remain in " + key + "; restoring the safe default table.");
            return fallback;
        }
        return List.copyOf(entries);
    }

    private static boolean getBoolean(Properties properties, String key, boolean fallback, Consumer<String> logger) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        logger.accept("Invalid boolean at " + key + ": '" + value + "'. Using " + fallback + ".");
        return fallback;
    }

    private static double getDouble(
            Properties properties, String key, double fallback, double minimum, double maximum, Consumer<String> logger
    ) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        try {
            double parsed = Double.parseDouble(value.trim());
            if (!Double.isFinite(parsed) || parsed < minimum || parsed > maximum) throw new NumberFormatException("out of range");
            return parsed;
        } catch (NumberFormatException exception) {
            logger.accept("Invalid number at " + key + ": '" + value + "'. Using " + fallback + ".");
            return fallback;
        }
    }

    private static void writeDefaults(Path file) throws IOException {
        String content = """
                # NexGens fluid generator settings (English only).
                # Player search radius in blocks. All game modes are eligible, including Creative and Spectator.
                player-search-radius=16
                use-deepslate-variants=true

                overworld.enabled=true
                overworld.base-chance=0
                overworld.chance-per-level=0.3
                overworld.max-chance=30
                # Format: namespace:block_id|min-level|weight;namespace:block_id|min-level|weight
                overworld.ores=minecraft:coal_ore|0|40;minecraft:copper_ore|5|25;minecraft:iron_ore|10|22;minecraft:lapis_ore|15|8;minecraft:redstone_ore|15|8;minecraft:gold_ore|20|8;minecraft:diamond_ore|30|3;minecraft:emerald_ore|40|1.5

                nether.enabled=true
                nether.base-chance=0
                nether.chance-per-level=0.3
                nether.max-chance=30
                nether.ores=minecraft:nether_quartz_ore|0|50;minecraft:nether_gold_ore|10|30;minecraft:ancient_debris|50|0.8
                """;
        try (OutputStream output = Files.newOutputStream(file)) {
            output.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }
}

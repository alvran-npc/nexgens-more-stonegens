package dev.nexgens.common;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/** Loads 0.0.3 feature settings and appends missing keys without replacing user-edited values. */
public final class NexGensFeatureSettingsLoader {
    private static final String FILE_NAME = "features.properties";
    private static final Map<String, String> DEFAULTS = defaults();
    private static final Map<String, String> DESCRIPTIONS = descriptions();

    private NexGensFeatureSettingsLoader() { }

    public static NexGensFeatureSettings load(Path configDirectory, Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        Path file = directory.resolve(FILE_NAME);
        Properties properties = new Properties();
        try {
            Files.createDirectories(directory);
            createOrAppendMissingKeys(file);
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage() + ". Using safe defaults.");
            return NexGensFeatureSettings.defaults();
        }

        NexGensFeatureSettings fallback = NexGensFeatureSettings.defaults();
        boolean silkTouch = bool(properties, "silk-touch-spawners", fallback.silkTouchSpawners(), warningLogger);
        boolean dropExperience = bool(properties, "silk-touch-spawners-drop-experience",
                fallback.silkTouchSpawnerExperience(), warningLogger);
        boolean anvilEnabled = bool(properties, "anvil-restore.enabled", fallback.anvilRestoreEnabled(), warningLogger);
        String repairItem = nonBlank(properties, "anvil-restore.repair-item", fallback.anvilRepairItem(), warningLogger);
        int consumed = integer(properties, "anvil-restore.items-consumed-per-stage",
                fallback.anvilItemsConsumedPerStage(), 1, 64, warningLogger);
        return new NexGensFeatureSettings(silkTouch, dropExperience, anvilEnabled, repairItem, consumed);
    }

    private static void createOrAppendMissingKeys(Path file) throws IOException {
        if (Files.notExists(file)) {
            StringBuilder initial = new StringBuilder("# NexGens 0.0.3 world interaction settings. Missing values are added automatically.\n");
            DEFAULTS.forEach((key, value) -> appendSetting(initial, key, value));
            Files.writeString(file, initial, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            return;
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Set<String> present = new TreeSet<>();
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) continue;
            int separator = trimmed.indexOf('=');
            if (separator < 0) separator = trimmed.indexOf(':');
            if (separator > 0) present.add(trimmed.substring(0, separator).trim());
        }

        List<Map.Entry<String, String>> missing = new ArrayList<>();
        for (Map.Entry<String, String> entry : DEFAULTS.entrySet()) {
            if (!present.contains(entry.getKey())) missing.add(entry);
        }
        if (!missing.isEmpty()) {
            String existing = String.join("\n", lines);
            String prefix = existing.isEmpty() || existing.endsWith("\n") ? "" : "\n";
            StringBuilder append = new StringBuilder(prefix)
                    .append("\n# Added by NexGens because these settings were missing; existing values were kept.\n");
            for (Map.Entry<String, String> entry : missing) {
                appendSetting(append, entry.getKey(), entry.getValue());
            }
            Files.writeString(file, append, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        }
    }

    private static void appendSetting(StringBuilder output, String key, String value) {
        output.append("# ").append(DESCRIPTIONS.getOrDefault(key, "NexGens setting."))
                .append('\n').append(key).append('=').append(value).append('\n');
    }

    private static boolean bool(Properties properties, String key, boolean fallback, Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        if (raw.trim().equalsIgnoreCase("true")) return true;
        if (raw.trim().equalsIgnoreCase("false")) return false;
        logger.accept("Invalid boolean at " + key + ": '" + raw + "'. Using " + fallback + ".");
        return fallback;
    }

    private static int integer(Properties properties, String key, int fallback, int min, int max,
                               Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < min || value > max) throw new NumberFormatException("out of range");
            return value;
        } catch (NumberFormatException exception) {
            logger.accept("Invalid integer at " + key + ": '" + raw + "'. Using " + fallback + ".");
            return fallback;
        }
    }

    private static String nonBlank(Properties properties, String key, String fallback, Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        String value = raw.trim();
        if (value.isEmpty() || !value.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) {
            logger.accept("Invalid item identifier at " + key + ": '" + raw + "'. Using " + fallback + ".");
            return fallback;
        }
        return value;
    }

    private static Map<String, String> defaults() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("silk-touch-spawners", "true");
        values.put("silk-touch-spawners-drop-experience", "false");
        values.put("anvil-restore.enabled", "true");
        values.put("anvil-restore.repair-item", "minecraft:iron_block");
        values.put("anvil-restore.items-consumed-per-stage", "1");
        return Map.copyOf(values);
    }

    private static Map<String, String> descriptions() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("silk-touch-spawners", "Allow a Netherite Pickaxe with Silk Touch to collect vanilla spawners.");
        values.put("silk-touch-spawners-drop-experience", "Keep the vanilla experience drop when a spawner is collected; disabled by default.");
        values.put("anvil-restore.enabled", "Allow damaged and chipped anvils to be repaired one stage at a time.");
        values.put("anvil-restore.repair-item", "Item identifier required to repair an anvil; default is one Block of Iron.");
        values.put("anvil-restore.items-consumed-per-stage", "Number of repair items consumed for each anvil restoration stage (1-64).");
        return Map.copyOf(values);
    }
}

package dev.nexgens.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Consumer;

/** Loader-neutral configuration parser for the portable generator. */
public final class AutoGeneratorConfigLoader {
    private static final String FILE_NAME = "auto-generator.properties";

    private AutoGeneratorConfigLoader() { }

    public static AutoGeneratorSettings load(Path configDirectory, Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        Path file = directory.resolve(FILE_NAME);
        Properties properties = new Properties();
        try {
            Files.createDirectories(directory);
            if (Files.notExists(file)) Files.writeString(file, defaultsText(), StandardCharsets.UTF_8);
            try (InputStream input = Files.newInputStream(file)) {
                properties.load(input);
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage() + ". Using safe defaults.");
            return AutoGeneratorSettings.defaults();
        }

        AutoGeneratorSettings fallback = AutoGeneratorSettings.defaults();
        boolean enabled = bool(properties, "enabled", fallback.enabled(), warningLogger);
        int interval = integer(properties, "interval-ticks", fallback.intervalTicks(), 1, 72_000, warningLogger);
        int fortune = integer(properties, "fortune-level", fallback.fortuneLevel(), 0, 10, warningLogger);
        AutoGeneratorSettings.OutputMode output = enumeration(properties, "output-mode",
                AutoGeneratorSettings.OutputMode.class, fallback.outputMode(), warningLogger);
        AutoGeneratorSettings.OwnerOfflineFallback ownerFallback = enumeration(properties,
                "owner-offline-fallback", AutoGeneratorSettings.OwnerOfflineFallback.class,
                fallback.ownerOfflineFallback(), warningLogger);
        AutoGeneratorSettings.AccessMode access = enumeration(properties, "access-mode",
                AutoGeneratorSettings.AccessMode.class, fallback.accessMode(), warningLogger);
        return new AutoGeneratorSettings(enabled, interval, output, fortune, ownerFallback, access);
    }

    private static boolean bool(Properties p, String key, boolean fallback, Consumer<String> logger) {
        String raw = p.getProperty(key);
        if (raw == null) return fallback;
        if (raw.trim().equalsIgnoreCase("true")) return true;
        if (raw.trim().equalsIgnoreCase("false")) return false;
        logger.accept("Invalid boolean at " + key + ": '" + raw + "'. Using " + fallback + ".");
        return fallback;
    }

    private static int integer(Properties p, String key, int fallback, int min, int max, Consumer<String> logger) {
        String raw = p.getProperty(key);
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

    private static <E extends Enum<E>> E enumeration(
            Properties p, String key, Class<E> type, E fallback, Consumer<String> logger
    ) {
        String raw = p.getProperty(key);
        if (raw == null) return fallback;
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            logger.accept("Invalid value at " + key + ": '" + raw + "'. Using " + fallback + ".");
            return fallback;
        }
    }

    private static String defaultsText() {
        return """
                # Auto Cobble Nether Gens settings. All values are validated on load.
                enabled=true
                # One generation attempt every N server ticks (20 ticks = 1 second).
                interval-ticks=20
                # BLOCK returns vanilla ore resources (raw metals, coal, gems) or the base block item.
                # LOOT uses the selected block's loot table and the configured Fortune level.
                output-mode=BLOCK
                # Fortune level used only by LOOT mode.
                fortune-level=0
                # NEAREST_PLAYER uses the nearest online player in any game mode when the owner is offline.
                # LEVEL_ZERO uses level 0 when the owner is offline.
                owner-offline-fallback=NEAREST_PLAYER
                # OWNER_ONLY permits the owner and operators. EVERYONE permits all players.
                access-mode=OWNER_ONLY
                """;
    }
}

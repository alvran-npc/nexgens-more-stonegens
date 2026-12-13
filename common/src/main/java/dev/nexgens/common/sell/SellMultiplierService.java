package dev.nexgens.common.sell;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Combines player, dimension and currently-active event multipliers multiplicatively.
 * Player and dimension overrides are stored in config files; event overrides are transient
 * and are intended to be controlled by the Timed Events module.
 */
public final class SellMultiplierService {
    private final Map<UUID, BigDecimal> playerMultipliers;
    private final Map<String, BigDecimal> dimensionMultipliers;
    private final Map<String, BigDecimal> eventMultipliers = new LinkedHashMap<>();
    private final Path playerFile;
    private final Path dimensionFile;
    private final Runnable serverThreadCheck;
    private final Consumer<String> warningLogger;

    private SellMultiplierService(Map<UUID, BigDecimal> playerMultipliers,
                                  Map<String, BigDecimal> dimensionMultipliers,
                                  Path playerFile, Path dimensionFile,
                                  Runnable serverThreadCheck, Consumer<String> warningLogger) {
        this.playerMultipliers = new LinkedHashMap<>(playerMultipliers);
        this.dimensionMultipliers = new LinkedHashMap<>(dimensionMultipliers);
        this.playerFile = playerFile;
        this.dimensionFile = dimensionFile;
        this.serverThreadCheck = Objects.requireNonNull(serverThreadCheck, "serverThreadCheck");
        this.warningLogger = Objects.requireNonNull(warningLogger, "warningLogger");
    }

    public static SellMultiplierService load(Path configDirectory, Runnable serverThreadCheck,
                                             Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        Path playerFile = directory.resolve("sell-player-multipliers.properties");
        Path dimensionFile = directory.resolve("sell-dimension-multipliers.properties");
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            warningLogger.accept("Could not create sell multiplier config directory: " + exception.getMessage());
        }
        Map<UUID, BigDecimal> players = loadPlayers(playerFile, warningLogger);
        Map<String, BigDecimal> dimensions = loadDimensions(dimensionFile, warningLogger);
        return new SellMultiplierService(players, dimensions, playerFile, dimensionFile,
                serverThreadCheck, warningLogger);
    }

    public BigDecimal effectiveMultiplier(UUID playerId, String dimension, BigDecimal cap) {
        serverThreadCheck.run();
        BigDecimal result = playerMultipliers.getOrDefault(playerId, BigDecimal.ONE)
                .multiply(dimensionMultipliers.getOrDefault(dimension, BigDecimal.ONE));
        for (BigDecimal eventMultiplier : eventMultipliers.values()) {
            result = result.multiply(eventMultiplier);
        }
        BigDecimal capped = result.min(cap).stripTrailingZeros();
        // Keep whole-number multipliers at scale 0 (e.g. 10 rather than 1E+1).
        // This produces stable, human-friendly values for API consumers and tests.
        return capped.scale() < 0 ? capped.setScale(0) : capped;
    }

    public void setPlayerMultiplier(UUID playerId, BigDecimal multiplier) {
        serverThreadCheck.run();
        Objects.requireNonNull(playerId, "playerId");
        validateMultiplier(multiplier);
        if (BigDecimal.ONE.compareTo(multiplier) == 0) playerMultipliers.remove(playerId);
        else playerMultipliers.put(playerId, multiplier.stripTrailingZeros());
        savePlayers();
    }

    public void setDimensionMultiplier(String dimension, BigDecimal multiplier) {
        serverThreadCheck.run();
        validateKey(dimension, "dimension");
        validateMultiplier(multiplier);
        if (BigDecimal.ONE.compareTo(multiplier) == 0) dimensionMultipliers.remove(dimension);
        else dimensionMultipliers.put(dimension, multiplier.stripTrailingZeros());
        saveDimensions();
    }

    /** Adds or replaces an active event multiplier. Event multipliers are cleared on server stop. */
    public void setEventMultiplier(String eventId, BigDecimal multiplier) {
        serverThreadCheck.run();
        validateKey(eventId, "eventId");
        validateMultiplier(multiplier);
        eventMultipliers.put(eventId, multiplier.stripTrailingZeros());
    }

    public void clearEventMultiplier(String eventId) {
        serverThreadCheck.run();
        if (eventId != null) eventMultipliers.remove(eventId);
    }

    public void clearEventMultipliers() {
        serverThreadCheck.run();
        eventMultipliers.clear();
    }

    public Map<String, BigDecimal> activeEventMultipliers() {
        serverThreadCheck.run();
        return Map.copyOf(eventMultipliers);
    }

    public Map<UUID, BigDecimal> playerMultipliers() {
        serverThreadCheck.run();
        return Map.copyOf(playerMultipliers);
    }

    public Map<String, BigDecimal> dimensionMultipliers() {
        serverThreadCheck.run();
        return Map.copyOf(dimensionMultipliers);
    }

    private static void validateMultiplier(BigDecimal multiplier) {
        Objects.requireNonNull(multiplier, "multiplier");
        if (multiplier.compareTo(BigDecimal.ZERO) <= 0 || multiplier.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException("Sell multiplier must be greater than 0 and no more than 1000");
        }
    }

    private static void validateKey(String value, String name) {
        if (value == null || value.isBlank() || value.length() > 128 || value.indexOf('=') >= 0) {
            throw new IllegalArgumentException(name + " must be a non-empty key of at most 128 characters");
        }
    }

    private static Map<UUID, BigDecimal> loadPlayers(Path file, Consumer<String> warningLogger) {
        ensureTextFile(file, "# Per-player sell multipliers. Keys are player UUIDs.\n", warningLogger);
        Map<UUID, BigDecimal> result = new LinkedHashMap<>();
        for (KeyValue pair : readKeyValues(file, warningLogger)) {
            try {
                result.put(UUID.fromString(pair.key()), parseMultiplier(pair.value()));
            } catch (RuntimeException exception) {
                warningLogger.accept("Skipping invalid player sell multiplier '" + pair.key()
                        + "' in " + file.getFileName());
            }
        }
        return result;
    }

    private static Map<String, BigDecimal> loadDimensions(Path file, Consumer<String> warningLogger) {
        ensureTextFile(file, "# Per-dimension sell multipliers. Example: minecraft:the_nether=1.25\n", warningLogger);
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        for (KeyValue pair : readKeyValues(file, warningLogger)) {
            try {
                validateKey(pair.key(), "dimension");
                result.put(pair.key(), parseMultiplier(pair.value()));
            } catch (RuntimeException exception) {
                warningLogger.accept("Skipping invalid dimension sell multiplier '" + pair.key()
                        + "' in " + file.getFileName());
            }
        }
        return result;
    }

    private static void ensureTextFile(Path file, String defaults, Consumer<String> warningLogger) {
        try {
            if (Files.notExists(file)) Files.writeString(file, defaults, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            warningLogger.accept("Could not create " + file + ": " + exception.getMessage());
        }
    }

    private static java.util.List<KeyValue> readKeyValues(Path file, Consumer<String> warningLogger) {
        java.util.List<KeyValue> result = new java.util.ArrayList<>();
        try {
            int lineNumber = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) continue;
                int separator = trimmed.indexOf('=');
                if (separator <= 0) {
                    warningLogger.accept("Skipping malformed entry at " + file.getFileName()
                            + ":" + lineNumber + ". Expected key=value.");
                    continue;
                }
                result.add(new KeyValue(trimmed.substring(0, separator).trim(),
                        trimmed.substring(separator + 1).trim()));
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage());
        }
        return result;
    }

    private record KeyValue(String key, String value) { }

    private static BigDecimal parseMultiplier(String raw) {
        BigDecimal value = new BigDecimal(raw.trim());
        validateMultiplier(value);
        return value.stripTrailingZeros();
    }

    private void savePlayers() {
        StringBuilder text = new StringBuilder("# Per-player sell multipliers. Keys are player UUIDs.\n");
        playerMultipliers.forEach((id, multiplier) -> text.append(id).append('=').append(multiplier.toPlainString()).append('\n'));
        write(playerFile, text.toString());
    }

    private void saveDimensions() {
        StringBuilder text = new StringBuilder("# Per-dimension sell multipliers. Keys use full dimension IDs.\n");
        dimensionMultipliers.forEach((id, multiplier) -> text.append(id).append('=').append(multiplier.toPlainString()).append('\n'));
        write(dimensionFile, text.toString());
    }

    private void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            warningLogger.accept("Could not save " + file + ": " + exception.getMessage());
        }
    }

}

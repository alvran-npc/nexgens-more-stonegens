package dev.nexgens.common.economy;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.Consumer;

/** Loader-neutral parser for config/nexgens/economy.properties. */
public final class EconomyConfigLoader {
    private static final String FILE_NAME = "economy.properties";

    private EconomyConfigLoader() { }

    public static EconomySettings load(Path configDirectory, Consumer<String> warningLogger) {
        Path directory = configDirectory.resolve("nexgens");
        Path file = directory.resolve(FILE_NAME);
        Properties properties = new Properties();
        try {
            Files.createDirectories(directory);
            if (Files.notExists(file)) Files.writeString(file, defaultsText(), StandardCharsets.UTF_8);
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        } catch (IOException exception) {
            warningLogger.accept("Could not read " + file + ": " + exception.getMessage()
                    + ". Using safe economy defaults.");
            return EconomySettings.defaults();
        }

        EconomySettings defaults = EconomySettings.defaults();
        boolean enabled = bool(properties, "enabled", defaults.enabled(), warningLogger);
        String symbol = properties.getProperty("currency-symbol", defaults.currencySymbol()).trim();
        if (symbol.isEmpty()) {
            warningLogger.accept("Invalid currency-symbol: value cannot be blank. Using "
                    + defaults.currencySymbol() + ".");
            symbol = defaults.currencySymbol();
        }
        int decimals = integer(properties, "decimal-places", defaults.decimalPlaces(), 0, 4, warningLogger);
        char grouping = separator(properties, "grouping-separator", defaults.groupingSeparator(), warningLogger);
        char decimal = separator(properties, "decimal-separator", defaults.decimalSeparator(), warningLogger);
        if (grouping == decimal) {
            warningLogger.accept("grouping-separator and decimal-separator must differ. Using default separators.");
            grouping = defaults.groupingSeparator();
            decimal = defaults.decimalSeparator();
        }
        long defaultStartingBalance = BigDecimal.TEN.movePointRight(decimals).longValueExact();
        long starting = startingBalance(properties.getProperty("starting-balance", "10.00"),
                decimals, defaultStartingBalance, warningLogger);
        return new EconomySettings(enabled, symbol, decimals, grouping, decimal, starting);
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

    private static char separator(Properties properties, String key, char fallback, Consumer<String> logger) {
        String raw = properties.getProperty(key);
        if (raw == null) return fallback;
        if (raw.length() == 1 && !Character.isWhitespace(raw.charAt(0))) return raw.charAt(0);
        logger.accept("Invalid separator at " + key + ": '" + raw + "'. Using '" + fallback + "'.");
        return fallback;
    }

    private static long startingBalance(String raw, int decimalPlaces, long fallback, Consumer<String> logger) {
        try {
            BigDecimal value = new BigDecimal(raw.trim());
            if (value.signum() < 0) throw new ArithmeticException("negative balance");
            return value.movePointRight(decimalPlaces).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
        } catch (RuntimeException exception) {
            logger.accept("Invalid starting-balance: '" + raw + "'. Using " +
                    BigDecimal.valueOf(fallback, decimalPlaces).toPlainString() + ".");
            return fallback;
        }
    }

    private static String defaultsText() {
        return """
                # NexGens economy settings. Amounts in commands use the configured decimal separator.
                enabled=true
                # Currency text displayed before every balance.
                currency-symbol=$
                # Number of decimal places stored and displayed for money.
                decimal-places=2
                grouping-separator=,
                decimal-separator=.
                # New accounts receive this starting balance the first time they join.
                starting-balance=10.00
                """;
    }
}

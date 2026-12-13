package dev.nexgens.common.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.OptionalLong;

/** Parses and formats money without using floating-point arithmetic. */
public final class EconomyMoney {
    private EconomyMoney() { }

    public static OptionalLong parse(String input, EconomySettings settings) {
        return parse(input, settings, false);
    }

    public static OptionalLong parse(String input, EconomySettings settings, boolean allowZero) {
        if (input == null || input.isBlank()) return OptionalLong.empty();
        String raw = input.trim();
        String[] decimalParts = raw.split(java.util.regex.Pattern.quote(
                String.valueOf(settings.decimalSeparator())), -1);
        if (decimalParts.length > 2) return OptionalLong.empty();

        String integerPart = decimalParts[0];
        String fractionPart = decimalParts.length == 2 ? decimalParts[1] : null;
        if (fractionPart != null && (settings.decimalPlaces() == 0 || fractionPart.isEmpty()
                || fractionPart.length() > settings.decimalPlaces() || !isDigits(fractionPart))) {
            return OptionalLong.empty();
        }
        if (integerPart.isEmpty() && fractionPart == null) return OptionalLong.empty();
        if (integerPart.isEmpty()) integerPart = "0";

        String grouping = String.valueOf(settings.groupingSeparator());
        if (integerPart.contains(grouping)) {
            String[] groups = integerPart.split(java.util.regex.Pattern.quote(grouping), -1);
            if (groups.length < 2 || groups[0].isEmpty() || groups[0].length() > 3 || !isDigits(groups[0])) {
                return OptionalLong.empty();
            }
            for (int index = 1; index < groups.length; index++) {
                if (groups[index].length() != 3 || !isDigits(groups[index])) return OptionalLong.empty();
            }
            integerPart = String.join("", groups);
        } else if (!isDigits(integerPart)) {
            return OptionalLong.empty();
        }

        String normalized = integerPart + (fractionPart == null ? "" : "." + fractionPart);
        try {
            BigDecimal amount = new BigDecimal(normalized);
            if (amount.signum() < 0 || (!allowZero && amount.signum() == 0)) return OptionalLong.empty();
            long minor = amount.movePointRight(settings.decimalPlaces())
                    .setScale(0, RoundingMode.UNNECESSARY).longValueExact();
            return (allowZero ? minor >= 0 : minor > 0) ? OptionalLong.of(minor) : OptionalLong.empty();
        } catch (ArithmeticException | NumberFormatException exception) {
            return OptionalLong.empty();
        }
    }

    private static boolean isDigits(String value) {
        if (value.isEmpty()) return false;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < '0' || character > '9') return false;
        }
        return true;
    }

    public static String format(long minorUnits, EconomySettings settings) {
        boolean negative = minorUnits < 0;
        BigDecimal amount = BigDecimal.valueOf(minorUnits).movePointLeft(settings.decimalPlaces()).abs();
        String raw = amount.setScale(settings.decimalPlaces(), RoundingMode.UNNECESSARY).toPlainString();
        int decimalIndex = raw.indexOf('.');
        String integer = decimalIndex < 0 ? raw : raw.substring(0, decimalIndex);
        String fraction = decimalIndex < 0 ? "" : raw.substring(decimalIndex + 1);
        StringBuilder grouped = new StringBuilder(integer.length() + integer.length() / 3);
        for (int index = 0; index < integer.length(); index++) {
            if (index > 0 && (integer.length() - index) % 3 == 0) grouped.append(settings.groupingSeparator());
            grouped.append(integer.charAt(index));
        }
        StringBuilder result = new StringBuilder();
        if (negative) result.append('-');
        result.append(settings.currencySymbol()).append(grouped);
        if (!fraction.isEmpty()) result.append(settings.decimalSeparator()).append(fraction);
        return result.toString();
    }
}

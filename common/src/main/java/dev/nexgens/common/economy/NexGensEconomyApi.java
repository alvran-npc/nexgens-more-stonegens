package dev.nexgens.common.economy;

import java.util.UUID;

/**
 * Public NexGens economy API. All amounts are integer minor units: with two decimal places,
 * 1250 represents 12.50 currency units. Every method must be called on the logical server thread.
 */
public interface NexGensEconomyApi {
    boolean isEnabled();

    /** Number of decimal digits used to represent one full currency unit. */
    int getDecimalPlaces();

    /** Returns a player's balance, or the configured starting balance for a not-yet-created account. */
    long getBalance(UUID playerId);

    /** Creates an account with the configured starting balance when it does not exist. */
    void ensureAccount(UUID playerId);

    /** Adds a positive amount. Returns false when disabled, invalid, or overflowing. */
    boolean deposit(UUID playerId, long amountMinorUnits);

    /** Removes a positive amount. Returns false when disabled or funds are insufficient. */
    boolean withdraw(UUID playerId, long amountMinorUnits);

    /** Replaces a player's balance. Negative balances are not allowed. */
    boolean setBalance(UUID playerId, long amountMinorUnits);

    /** Atomically transfers money between two accounts. */
    boolean transfer(UUID from, UUID to, long amountMinorUnits);

    /** Formats an amount using the active currency settings. */
    String format(long amountMinorUnits);
}

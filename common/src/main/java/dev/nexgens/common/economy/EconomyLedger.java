package dev.nexgens.common.economy;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** World-backed account operations shared by the Fabric and NeoForge adapters. */
public final class EconomyLedger implements NexGensEconomyApi {
    private final Map<UUID, Long> balances;
    private final Supplier<EconomySettings> settings;
    private final Runnable dirtyMarker;
    private final Runnable serverThreadCheck;

    public EconomyLedger(Map<UUID, Long> balances, Supplier<EconomySettings> settings,
                         Runnable dirtyMarker, Runnable serverThreadCheck) {
        this.balances = Objects.requireNonNull(balances, "balances");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.dirtyMarker = Objects.requireNonNull(dirtyMarker, "dirtyMarker");
        this.serverThreadCheck = Objects.requireNonNull(serverThreadCheck, "serverThreadCheck");
    }

    @Override public boolean isEnabled() { serverThreadCheck.run(); return settings.get().enabled(); }

    @Override public int getDecimalPlaces() { serverThreadCheck.run(); return settings.get().decimalPlaces(); }

    @Override public long getBalance(UUID playerId) {
        serverThreadCheck.run();
        Objects.requireNonNull(playerId, "playerId");
        return balances.getOrDefault(playerId, settings.get().startingBalanceMinorUnits());
    }

    @Override public void ensureAccount(UUID playerId) {
        serverThreadCheck.run();
        Objects.requireNonNull(playerId, "playerId");
        if (!settings.get().enabled()) return;
        if (!balances.containsKey(playerId)) {
            balances.put(playerId, settings.get().startingBalanceMinorUnits());
            dirtyMarker.run();
        }
    }

    @Override public boolean deposit(UUID playerId, long amountMinorUnits) {
        serverThreadCheck.run();
        if (!settings.get().enabled() || playerId == null || amountMinorUnits <= 0) return false;
        ensureAccount(playerId);
        long current = balances.get(playerId);
        try {
            balances.put(playerId, Math.addExact(current, amountMinorUnits));
            dirtyMarker.run();
            return true;
        } catch (ArithmeticException exception) {
            return false;
        }
    }

    @Override public boolean withdraw(UUID playerId, long amountMinorUnits) {
        serverThreadCheck.run();
        if (!settings.get().enabled() || playerId == null || amountMinorUnits <= 0) return false;
        ensureAccount(playerId);
        long current = balances.get(playerId);
        if (current < amountMinorUnits) return false;
        balances.put(playerId, current - amountMinorUnits);
        dirtyMarker.run();
        return true;
    }

    @Override public boolean setBalance(UUID playerId, long amountMinorUnits) {
        serverThreadCheck.run();
        if (!settings.get().enabled() || playerId == null || amountMinorUnits < 0) return false;
        balances.put(playerId, amountMinorUnits);
        dirtyMarker.run();
        return true;
    }

    @Override public boolean transfer(UUID from, UUID to, long amountMinorUnits) {
        serverThreadCheck.run();
        if (!settings.get().enabled() || from == null || to == null || from.equals(to)
                || amountMinorUnits <= 0) return false;
        ensureAccount(from);
        ensureAccount(to);
        long senderBalance = balances.get(from);
        long receiverBalance = balances.get(to);
        if (senderBalance < amountMinorUnits) return false;
        final long newReceiverBalance;
        try {
            newReceiverBalance = Math.addExact(receiverBalance, amountMinorUnits);
        } catch (ArithmeticException exception) {
            return false;
        }
        balances.put(from, senderBalance - amountMinorUnits);
        balances.put(to, newReceiverBalance);
        dirtyMarker.run();
        return true;
    }

    @Override public String format(long amountMinorUnits) {
        serverThreadCheck.run();
        return EconomyMoney.format(amountMinorUnits, settings.get());
    }
}

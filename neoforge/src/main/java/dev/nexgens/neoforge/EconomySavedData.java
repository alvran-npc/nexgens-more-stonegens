package dev.nexgens.neoforge;

import dev.nexgens.common.economy.EconomyLedger;
import dev.nexgens.common.economy.EconomySettings;
import dev.nexgens.common.economy.NexGensEconomyApi;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Player balances persisted inside the world's overworld data storage. */
public final class EconomySavedData extends SavedData {
    private static final String DATA_NAME = "nexgens_economy";
    private static final Factory<EconomySavedData> FACTORY = new Factory<>(
            EconomySavedData::new, EconomySavedData::load, DataFixTypes.LEVEL);

    private final Map<UUID, Long> balances = new HashMap<>();
    private final Map<UUID, PendingSale> pendingSales = new HashMap<>();

    private EconomySavedData() { }

    public static EconomySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public NexGensEconomyApi createApi(MinecraftServer server, Supplier<EconomySettings> settings) {
        return new EconomyLedger(balances, settings, () -> markDirtyAndFlush(server), () -> {
            if (!server.isSameThread()) {
                throw new IllegalStateException("NexGens economy API must be called on the server thread.");
            }
        });
    }


    /** Stores the post-sale inventory snapshot before it is applied to the player. */
    public boolean beginSale(MinecraftServer server, UUID playerId, long amountMinorUnits,
                             long balanceBefore, ListTag inventoryAfter) {
        requireServerThread(server);
        if (playerId == null || amountMinorUnits <= 0 || balanceBefore < 0 || inventoryAfter == null
                || pendingSales.containsKey(playerId)) {
            return false;
        }
        try {
            Math.addExact(balanceBefore, amountMinorUnits);
        } catch (ArithmeticException exception) {
            return false;
        }
        pendingSales.put(playerId, new PendingSale(amountMinorUnits, balanceBefore, inventoryAfter.copy()));
        markDirtyAndFlush(server);
        return true;
    }

    /** Returns a defensive copy of the inventory snapshot for pending sale recovery. */
    public ListTag pendingInventory(MinecraftServer server, UUID playerId) {
        requireServerThread(server);
        PendingSale sale = pendingSales.get(playerId);
        return sale == null ? null : sale.inventoryAfter().copy();
    }

    public boolean hasPendingSale(MinecraftServer server, UUID playerId) {
        requireServerThread(server);
        return pendingSales.containsKey(playerId);
    }

    /** Atomically credits the sale and removes its journal entry in the same world-data save. */
    public boolean completeSale(MinecraftServer server, UUID playerId) {
        requireServerThread(server);
        PendingSale sale = pendingSales.get(playerId);
        if (sale == null) return false;
        long currentBalance = balances.getOrDefault(playerId, sale.balanceBefore());
        final long updatedBalance;
        try {
            updatedBalance = Math.addExact(currentBalance, sale.amountMinorUnits());
        } catch (ArithmeticException exception) {
            return false;
        }
        balances.put(playerId, updatedBalance);
        pendingSales.remove(playerId);
        markDirtyAndFlush(server);
        return true;
    }

    private static void requireServerThread(MinecraftServer server) {
        if (server == null || !server.isSameThread()) {
            throw new IllegalStateException("NexGens sale journal must be accessed on the server thread.");
        }
    }

    private void markDirtyAndFlush(MinecraftServer server) {
        requireServerThread(server);
        setDirty();
        // Economy transactions are flushed immediately so a completed command is not
        // left only in memory until the next periodic world save.
        server.overworld().getDataStorage().save();
    }

    private static EconomySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        EconomySavedData data = new EconomySavedData();
        CompoundTag accounts = tag.getCompound("Balances");
        for (String key : accounts.getAllKeys()) {
            try {
                long value = accounts.getLong(key);
                if (value >= 0) data.balances.put(UUID.fromString(key), value);
            } catch (IllegalArgumentException ignored) {
                // Invalid account identifiers are skipped without preventing world loading.
            }
        }
        CompoundTag sales = tag.getCompound("PendingSales");
        for (String key : sales.getAllKeys()) {
            try {
                UUID playerId = UUID.fromString(key);
                CompoundTag sale = sales.getCompound(key);
                Tag rawInventory = sale.get("InventoryAfter");
                if (rawInventory instanceof ListTag inventoryAfter) {
                    long amount = sale.getLong("Amount");
                    long balanceBefore = sale.getLong("BalanceBefore");
                    if (amount > 0 && balanceBefore >= 0) {
                        data.pendingSales.put(playerId, new PendingSale(amount, balanceBefore, inventoryAfter.copy()));
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // Invalid sale journal entries are skipped without preventing world loading.
            }
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag accounts = new CompoundTag();
        balances.forEach((uuid, balance) -> accounts.putLong(uuid.toString(), balance));
        tag.put("Balances", accounts);
        CompoundTag sales = new CompoundTag();
        pendingSales.forEach((uuid, pending) -> {
            CompoundTag sale = new CompoundTag();
            sale.putLong("Amount", pending.amountMinorUnits());
            sale.putLong("BalanceBefore", pending.balanceBefore());
            sale.put("InventoryAfter", pending.inventoryAfter().copy());
            sales.put(uuid.toString(), sale);
        });
        tag.put("PendingSales", sales);
        return tag;
    }

    private record PendingSale(long amountMinorUnits, long balanceBefore, ListTag inventoryAfter) { }
}

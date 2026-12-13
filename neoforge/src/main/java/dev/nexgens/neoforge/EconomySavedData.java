package dev.nexgens.neoforge;

import dev.nexgens.common.economy.EconomyLedger;
import dev.nexgens.common.economy.EconomySettings;
import dev.nexgens.common.economy.NexGensEconomyApi;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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


    private void markDirtyAndFlush(MinecraftServer server) {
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
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag accounts = new CompoundTag();
        balances.forEach((uuid, balance) -> accounts.putLong(uuid.toString(), balance));
        tag.put("Balances", accounts);
        return tag;
    }
}

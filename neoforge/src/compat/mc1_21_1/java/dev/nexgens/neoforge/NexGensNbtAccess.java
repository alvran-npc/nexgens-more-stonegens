package dev.nexgens.neoforge;

import net.minecraft.nbt.CompoundTag;

/** Version adapter for CompoundTag primitive getters. */
final class NexGensNbtAccess {
    private NexGensNbtAccess() { }

    static String getString(CompoundTag tag, String key, String fallback) {
        String value = tag.getString(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.contains(key) ? tag.getInt(key) : fallback;
    }
}

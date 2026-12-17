package dev.nexgens.neoforge;

import net.minecraft.nbt.CompoundTag;

/** Version adapter for CompoundTag primitive getters. */
final class NexGensNbtAccess {
    private NexGensNbtAccess() { }

    static String getString(CompoundTag tag, String key, String fallback) {
        return tag.getString(key).filter(value -> !value.isBlank()).orElse(fallback);
    }

    static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.getInt(key).orElse(fallback);
    }
}

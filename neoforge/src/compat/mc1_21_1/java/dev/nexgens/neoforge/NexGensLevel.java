package dev.nexgens.neoforge;

import net.minecraft.world.level.LevelAccessor;

/** Logical-side compatibility adapter. */
public final class NexGensLevel {
    private NexGensLevel() { }
    public static boolean isClientSide(LevelAccessor level) { return level.isClientSide(); }
}

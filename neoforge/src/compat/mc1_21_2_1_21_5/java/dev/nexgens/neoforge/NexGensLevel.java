package dev.nexgens.neoforge;

import net.minecraft.world.level.Level;

/** Logical-side compatibility adapter. */
public final class NexGensLevel {
    private NexGensLevel() { }
    public static boolean isClientSide(Level level) { return level.isClientSide; }
}

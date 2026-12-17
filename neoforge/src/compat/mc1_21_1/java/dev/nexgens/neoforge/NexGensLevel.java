package dev.nexgens.neoforge;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;

/** Logical-side compatibility adapter. */
public final class NexGensLevel {
    private NexGensLevel() { }
    public static boolean isClientSide(LevelAccessor level) { return level.isClientSide(); }
    public static String dimensionId(Level level) { return level.dimension().location().toString(); }
}

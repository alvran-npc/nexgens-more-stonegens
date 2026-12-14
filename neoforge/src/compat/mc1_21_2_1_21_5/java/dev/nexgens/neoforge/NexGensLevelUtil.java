package dev.nexgens.neoforge;

import net.minecraft.world.level.Level;

/** Bridges the logical-side API for this Minecraft compatibility band. */
public final class NexGensLevelUtil {
    private NexGensLevelUtil() { }

    public static boolean isClientSide(Level level) {
        return level.isClientSide;
    }
}

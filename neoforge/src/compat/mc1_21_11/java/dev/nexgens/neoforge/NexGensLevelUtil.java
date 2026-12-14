package dev.nexgens.neoforge;

import net.minecraft.world.level.Level;

/** Minecraft 1.21.11 exposes the logical-side flag through a method. */
public final class NexGensLevelUtil {
    private NexGensLevelUtil() { }

    public static boolean isClientSide(Level level) {
        return level.isClientSide();
    }
}

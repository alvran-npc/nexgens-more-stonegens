package dev.nexgens.neoforge;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Bridges the command permission API for this Minecraft compatibility band. */
public final class NexGensPermissions {
    private NexGensPermissions() { }

    public static boolean hasCommandPermission(Player player, int level) {
        return player instanceof ServerPlayer serverPlayer && serverPlayer.hasPermissions(level);
    }

    public static boolean hasCommandPermission(CommandSourceStack source, int level) {
        return source.hasPermission(level);
    }
}

package dev.nexgens.neoforge;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.player.Player;

/** Minecraft 1.21.11 permission-set adapter. */
public final class NexGensPermissions {
    private NexGensPermissions() { }

    private static Permission commandPermission(int level) {
        return new Permission.HasCommandLevel(PermissionLevel.byId(level));
    }

    public static boolean hasCommandPermission(Player player, int level) {
        return player instanceof ServerPlayer serverPlayer
                && serverPlayer.permissions().hasPermission(commandPermission(level));
    }

    public static boolean hasCommandPermission(CommandSourceStack source, int level) {
        return source.permissions().hasPermission(commandPermission(level));
    }
}

package dev.nexgens.neoforge;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Predicate;

/** Permission adapter for Minecraft 1.21.11's permission-set API. */
public final class NexGensPermissions {
    private NexGensPermissions() { }
    public static boolean isOperator(Player player) {
        return player instanceof ServerPlayer serverPlayer
                && serverPlayer.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
    public static Predicate<CommandSourceStack> commandPermission() {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }
}

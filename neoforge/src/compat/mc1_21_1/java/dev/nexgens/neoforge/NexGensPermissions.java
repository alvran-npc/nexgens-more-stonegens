package dev.nexgens.neoforge;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Predicate;

/** Permission adapter for Minecraft 1.21.1-1.21.10. */
public final class NexGensPermissions {
    private NexGensPermissions() { }
    public static boolean isOperator(Player player) {
        return player instanceof ServerPlayer serverPlayer && serverPlayer.hasPermissions(2);
    }
    public static Predicate<CommandSourceStack> commandPermission() {
        return source -> source.hasPermission(2);
    }
}

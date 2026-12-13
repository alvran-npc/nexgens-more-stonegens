package dev.nexgens.neoforge;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.nexgens.common.economy.EconomyConfigLoader;
import dev.nexgens.common.economy.EconomyMoney;
import dev.nexgens.common.economy.EconomySettings;
import dev.nexgens.common.economy.NexGensEconomy;
import dev.nexgens.common.economy.NexGensEconomyApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Path;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.logging.Logger;

/** NeoForge lifecycle, command, and world-storage adapter for Economy Core. */
public final class NeoForgeEconomy {
    private static volatile EconomySettings settings = EconomySettings.defaults();
    private static volatile NexGensEconomyApi api;

    private NeoForgeEconomy() { }

    public static void reload(Path configDirectory, Logger logger) {
        settings = EconomyConfigLoader.load(configDirectory, logger::warning);
    }

    public static void start(MinecraftServer server) {
        api = EconomySavedData.get(server).createApi(server, () -> settings);
        NexGensEconomy.bind(api);
    }

    public static void stop() {
        NexGensEconomy.unbind(api);
        api = null;
    }

    public static void onPlayerJoin(Player player) {
        NexGensEconomyApi current = api;
        if (current != null && current.isEnabled()) current.ensureAccount(player.getUUID());
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("balance").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            NexGensEconomyApi economy = requireEconomy(context.getSource());
            long balance = economy.getBalance(player.getUUID());
            context.getSource().sendSuccess(() -> Component.literal("Balance: " + economy.format(balance)), false);
            return 1;
        }));

        dispatcher.register(Commands.literal("pay")
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", StringArgumentType.word()).executes(context -> {
                            ServerPlayer sender = context.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(context, "player");
                            NexGensEconomyApi economy = requireEconomy(context.getSource());
                            OptionalLong amount = parseAmount(context.getSource(), StringArgumentType.getString(context, "amount"));
                            if (amount.isEmpty()) return 0;
                            if (sender.getUUID().equals(target.getUUID())) {
                                context.getSource().sendFailure(Component.literal("You cannot pay yourself."));
                                return 0;
                            }
                            if (!economy.transfer(sender.getUUID(), target.getUUID(), amount.getAsLong())) {
                                context.getSource().sendFailure(Component.literal("Payment failed. Check your balance and try again."));
                                return 0;
                            }
                            String formatted = economy.format(amount.getAsLong());
                            context.getSource().sendSuccess(() -> Component.literal("You paid " + formatted + " to "
                                    + target.getGameProfile().getName() + "."), false);
                            target.sendSystemMessage(Component.literal("You received " + formatted + " from "
                                    + sender.getGameProfile().getName() + "."));
                            return 1;
                        }))));

        dispatcher.register(Commands.literal("nexgens").requires(source -> source.hasPermission(2))
                .then(Commands.literal("eco")
                        .then(Commands.literal("give").then(adminTargetArgument("give")))
                        .then(Commands.literal("take").then(adminTargetArgument("take")))
                        .then(Commands.literal("set").then(adminTargetArgument("set")))));
    }

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> adminTargetArgument(String action) {
        return Commands.argument("player", StringArgumentType.word())
                .then(Commands.argument("amount", StringArgumentType.word()).executes(context -> {
                    NexGensEconomyApi economy = requireEconomy(context.getSource());
                    String name = StringArgumentType.getString(context, "player");
                    GameProfile profile = resolveProfile(context.getSource().getServer(), name);
                    if (profile == null) {
                        context.getSource().sendFailure(Component.literal("Player '" + name
                                + "' is unknown. The player must have joined this server before."));
                        return 0;
                    }
                    OptionalLong amount = parseAmount(context.getSource(), StringArgumentType.getString(context, "amount"), action.equals("set"));
                    if (amount.isEmpty()) return 0;
                    UUID uuid = profile.getId();
                    boolean success = switch (action) {
                        case "give" -> economy.deposit(uuid, amount.getAsLong());
                        case "take" -> economy.withdraw(uuid, amount.getAsLong());
                        case "set" -> economy.setBalance(uuid, amount.getAsLong());
                        default -> false;
                    };
                    if (!success) {
                        context.getSource().sendFailure(Component.literal("Economy operation failed. Check the target balance and amount."));
                        return 0;
                    }
                    long balance = economy.getBalance(uuid);
                    context.getSource().sendSuccess(() -> Component.literal("Updated " + profile.getName()
                            + " balance: " + economy.format(balance)), true);
                    return 1;
                }));
    }

    private static GameProfile resolveProfile(MinecraftServer server, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return online.getGameProfile();
        return server.getProfileCache().get(name).orElse(null);
    }

    private static NexGensEconomyApi requireEconomy(CommandSourceStack source) throws CommandSyntaxException {
        NexGensEconomyApi current = api;
        if (current == null || !current.isEnabled()) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "NexGens Economy is disabled or not available in this world.")).create();
        }
        return current;
    }

    private static OptionalLong parseAmount(CommandSourceStack source, String raw) {
        return parseAmount(source, raw, false);
    }

    private static OptionalLong parseAmount(CommandSourceStack source, String raw, boolean allowZero) {
        OptionalLong amount = EconomyMoney.parse(raw, settings, allowZero);
        if (amount.isEmpty()) source.sendFailure(Component.literal("Invalid amount. Use a "
                + (allowZero ? "non-negative" : "positive") + " value with up to "
                + settings.decimalPlaces() + " decimal places."));
        return amount;
    }
}

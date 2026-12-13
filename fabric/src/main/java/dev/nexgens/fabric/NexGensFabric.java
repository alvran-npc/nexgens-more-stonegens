package dev.nexgens.fabric;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.logging.Logger;

public final class NexGensFabric implements ModInitializer {
    public static final Logger LOGGER = Logger.getLogger("NexGens");

    @Override
    public void onInitialize() {
        GeneratorHooks.reload(FabricLoader.getInstance().getConfigDir());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        LOGGER.info("NexGens Fabric entrypoint initialized. This development milestone targets Minecraft 1.21.1.");
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nexgens")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload")
                        .executes(context -> {
                            GeneratorHooks.reload(FabricLoader.getInstance().getConfigDir());
                            context.getSource().sendSuccess(() -> Component.literal("NexGens configuration reloaded."), true);
                            return 1;
                        })));
    }
}

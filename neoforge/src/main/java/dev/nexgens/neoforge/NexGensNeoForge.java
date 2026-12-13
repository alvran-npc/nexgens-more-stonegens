package dev.nexgens.neoforge;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@Mod("nexgens")
public final class NexGensNeoForge {
    public NexGensNeoForge(IEventBus modEventBus) {
        GeneratorHooks.reload(FMLPaths.CONFIGDIR.get());
        NeoForge.EVENT_BUS.addListener(this::onFluidPlace);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        event.setNewState(GeneratorHooks.transform(
                serverLevel,
                event.getPos(),
                event.getOriginalState(),
                event.getNewState()
        ));
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nexgens")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload")
                        .executes(context -> {
                            GeneratorHooks.reload(FMLPaths.CONFIGDIR.get());
                            context.getSource().sendSuccess(
                                    () -> Component.literal("NexGens configuration reloaded."), true);
                            return 1;
                        })));
    }
}

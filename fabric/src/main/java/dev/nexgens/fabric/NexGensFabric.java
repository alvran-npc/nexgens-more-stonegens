package dev.nexgens.fabric;

import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorSettings;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.logging.Logger;

public final class NexGensFabric implements ModInitializer {
    public static final String MOD_ID = "nexgens";
    public static final Logger LOGGER = Logger.getLogger("NexGens");
    public static final AutoGenBlock AUTO_BLOCK = (AutoGenBlock) net.minecraft.core.Registry.register(
            BuiltInRegistries.BLOCK, id("auto_cobble_nether_gens"),
            new AutoGenBlock(BlockBehaviour.Properties.of().strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    public static final Item AUTO_ITEM = net.minecraft.core.Registry.register(
            BuiltInRegistries.ITEM, id("auto_cobble_nether_gens"), new AutoGenBlockItem(AUTO_BLOCK, AutoGenBlockItem.createProperties()));
    public static final BlockEntityType<AutoGenBlockEntity> AUTO_BE_TYPE = net.minecraft.core.Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("auto_cobble_nether_gens"),
            BlockEntityType.Builder.of(AutoGenBlockEntity::new, AUTO_BLOCK).build(null));
    public static final CreativeModeTab CREATIVE_TAB = net.minecraft.core.Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, id("nexgens"),
            FabricItemGroup.builder().title(Component.translatable("itemGroup.nexgens"))
                    .icon(() -> new ItemStack(AUTO_ITEM)).displayItems((parameters, output) -> output.accept(AUTO_ITEM)).build());
    public static volatile AutoGeneratorSettings AUTO_SETTINGS = AutoGeneratorSettings.defaults();

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(MOD_ID, path); }

    @Override
    public void onInitialize() {
        // Resolve configured block IDs only after all mods have registered their blocks.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            FabricSell.bindServer(server);
            reloadAll();
            FabricEconomy.start(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            FabricSell.stop();
            FabricEconomy.stop();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            FabricEconomy.onPlayerJoin(handler.player);
            FabricSell.onPlayerJoin(handler.player);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!state.is(AUTO_BLOCK)) return true;
            if (!(blockEntity instanceof AutoGenBlockEntity generator)) return false;
            boolean operator = player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                    && serverPlayer.hasPermissions(2);
            boolean privileged = player.isCreative() || operator;
            if (!privileged && !generator.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot break this generator."), true);
                return false;
            }
            if (!privileged && !player.getMainHandItem().is(Items.DIAMOND_PICKAXE)) {
                player.displayClientMessage(Component.literal("Requires a Diamond Pickaxe."), true);
                return false;
            }
            return true;
        });
        LOGGER.info("NexGens Fabric initialized for Minecraft 1.21.1.");
    }

    public static void reloadAll() {
        var configDirectory = FabricLoader.getInstance().getConfigDir();
        GeneratorHooks.reload(configDirectory);
        AUTO_SETTINGS = AutoGeneratorConfigLoader.load(configDirectory, LOGGER::warning);
        FabricEconomy.reload(configDirectory, LOGGER);
        FabricSell.reload(configDirectory, LOGGER);
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        FabricEconomy.registerCommands(dispatcher);
        FabricSell.registerCommands(dispatcher);
        dispatcher.register(Commands.literal("nexgens").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> {
                    reloadAll();
                    context.getSource().sendSuccess(() -> Component.literal("NexGens configuration reloaded."), true);
                    return 1;
                })));
    }
}

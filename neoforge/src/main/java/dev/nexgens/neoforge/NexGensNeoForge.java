package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorSettings;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.function.Supplier;
import java.util.logging.Logger;

@Mod(NexGensNeoForge.MOD_ID)
public final class NexGensNeoForge {
    public static final String MOD_ID = "nexgens";
    public static final Logger LOGGER = Logger.getLogger("NexGens");
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final Supplier<AutoGenBlock> AUTO_BLOCK = BLOCKS.register("auto_cobble_nether_gens",
            () -> new AutoGenBlock(BlockBehaviour.Properties.of().strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    public static final Supplier<Item> AUTO_ITEM = ITEMS.register("auto_cobble_nether_gens",
            () -> new AutoGenBlockItem(AUTO_BLOCK.get(), AutoGenBlockItem.createProperties()));
    public static final Supplier<BlockEntityType<AutoGenBlockEntity>> AUTO_BE_TYPE = BLOCK_ENTITIES.register(
            "auto_cobble_nether_gens", () -> BlockEntityType.Builder.of(AutoGenBlockEntity::new, AUTO_BLOCK.get()).build(null));
    public static final Supplier<CreativeModeTab> CREATIVE_TAB = TABS.register("nexgens", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.nexgens"))
            .icon(() -> new ItemStack(AUTO_ITEM.get()))
            .displayItems((parameters, output) -> output.accept(AUTO_ITEM.get())).build());
    public static volatile AutoGeneratorSettings AUTO_SETTINGS = AutoGeneratorSettings.defaults();

    public NexGensNeoForge(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
        modEventBus.addListener(this::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onFluidPlace);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onBreakBlock);
        LOGGER.info("NexGens NeoForge initialized for Minecraft 1.21.1.");
    }

    private void onServerStarted(ServerStartedEvent event) {
        // All registries are available now, including blocks supplied by other mods.
        NeoForgeSell.bindServer(event.getServer());
        reloadAll();
        NeoForgeEconomy.start(event.getServer());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        NeoForgeSell.stop();
        NeoForgeEconomy.stop();
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            NeoForgeEconomy.onPlayerJoin(player);
            NeoForgeSell.onPlayerJoin(player);
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                AUTO_BE_TYPE.get(), (blockEntity, side) -> blockEntity.extractionHandler());
    }

    private void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        event.setNewState(GeneratorHooks.transform(serverLevel, event.getPos(), event.getOriginalState(), event.getNewState()));
    }

    private void onBreakBlock(BlockEvent.BreakEvent event) {
        if (!event.getState().is(AUTO_BLOCK.get())) return;
        Player player = event.getPlayer();
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof AutoGenBlockEntity generator)) {
            event.setCanceled(true);
            return;
        }
        boolean operator = player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && serverPlayer.hasPermissions(2);
        boolean privileged = player.isCreative() || operator;
        if (!privileged && !generator.canAccess(player)) {
            player.displayClientMessage(Component.literal("You cannot break this generator."), true);
            event.setCanceled(true);
        } else if (!privileged && !player.getMainHandItem().is(Items.DIAMOND_PICKAXE)) {
            player.displayClientMessage(Component.literal("Requires a Diamond Pickaxe."), true);
            event.setCanceled(true);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        NeoForgeEconomy.registerCommands(event.getDispatcher());
        NeoForgeSell.registerCommands(event.getDispatcher());
        event.getDispatcher().register(Commands.literal("nexgens").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> {
                    reloadAll();
                    context.getSource().sendSuccess(() -> Component.literal("NexGens configuration reloaded."), true);
                    return 1;
                })));
    }

    public static void reloadAll() {
        GeneratorHooks.reload(FMLPaths.CONFIGDIR.get());
        reloadAutoSettings();
        NeoForgeEconomy.reload(FMLPaths.CONFIGDIR.get(), LOGGER);
        NeoForgeSell.reload(FMLPaths.CONFIGDIR.get(), LOGGER);
    }

    public static void reloadAutoSettings() {
        AUTO_SETTINGS = AutoGeneratorConfigLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
    }
}

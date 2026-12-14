package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import dev.nexgens.neoforge.recipe.NetheriteAutoGeneratorRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Logger;

@Mod(NexGensNeoForge.MOD_ID)
public final class NexGensNeoForge {
    public static final String MOD_ID = "nexgens";
    public static final Logger LOGGER = Logger.getLogger("NexGens");
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final Supplier<RecipeSerializer<NetheriteAutoGeneratorRecipe>> NETHERITE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("netherite_auto_generator", () -> NetheriteAutoGeneratorRecipe.SERIALIZER);

    private static Supplier<AutoGenBlock> registerBlock(AutoGeneratorType type) {
        // NeoForge 21.2.1-beta expects a concrete Properties instance as the third argument.
        // The registry helper applies the registered block ID to these properties.
        return BLOCKS.registerBlock(type.registryId(),
                properties -> new AutoGenBlock(properties, type),
                BlockBehaviour.Properties.of().strength(50.0F, 1200.0F)
                        .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK).noOcclusion());
    }

    private static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return ITEMS.registerItem(type.registryId(), properties ->
                new AutoGenBlockItem(block.get(), AutoGenBlockItem.createProperties(type, properties)));
    }

    public static final Supplier<AutoGenBlock> AUTO_BLOCK = registerBlock(AutoGeneratorType.LEGACY);
    public static final Supplier<AutoGenBlock> STONE_BLOCK = registerBlock(AutoGeneratorType.STONE);
    public static final Supplier<AutoGenBlock> COAL_BLOCK = registerBlock(AutoGeneratorType.COAL);
    public static final Supplier<AutoGenBlock> IRON_BLOCK = registerBlock(AutoGeneratorType.IRON);
    public static final Supplier<AutoGenBlock> COPPER_BLOCK = registerBlock(AutoGeneratorType.COPPER);
    public static final Supplier<AutoGenBlock> GOLD_BLOCK = registerBlock(AutoGeneratorType.GOLD);
    public static final Supplier<AutoGenBlock> DIAMOND_BLOCK = registerBlock(AutoGeneratorType.DIAMOND);
    public static final Supplier<AutoGenBlock> EMERALD_BLOCK = registerBlock(AutoGeneratorType.EMERALD);
    public static final Supplier<AutoGenBlock> LAPIS_BLOCK = registerBlock(AutoGeneratorType.LAPIS);
    public static final Supplier<AutoGenBlock> AMETHYST_BLOCK = registerBlock(AutoGeneratorType.AMETHYST);
    public static final Supplier<AutoGenBlock> NETHERITE_BLOCK = registerBlock(AutoGeneratorType.NETHERITE);

    public static final Supplier<Item> AUTO_ITEM = registerItem(AutoGeneratorType.LEGACY, AUTO_BLOCK);
    public static final Supplier<Item> STONE_ITEM = registerItem(AutoGeneratorType.STONE, STONE_BLOCK);
    public static final Supplier<Item> COAL_ITEM = registerItem(AutoGeneratorType.COAL, COAL_BLOCK);
    public static final Supplier<Item> IRON_ITEM = registerItem(AutoGeneratorType.IRON, IRON_BLOCK);
    public static final Supplier<Item> COPPER_ITEM = registerItem(AutoGeneratorType.COPPER, COPPER_BLOCK);
    public static final Supplier<Item> GOLD_ITEM = registerItem(AutoGeneratorType.GOLD, GOLD_BLOCK);
    public static final Supplier<Item> DIAMOND_ITEM = registerItem(AutoGeneratorType.DIAMOND, DIAMOND_BLOCK);
    public static final Supplier<Item> EMERALD_ITEM = registerItem(AutoGeneratorType.EMERALD, EMERALD_BLOCK);
    public static final Supplier<Item> LAPIS_ITEM = registerItem(AutoGeneratorType.LAPIS, LAPIS_BLOCK);
    public static final Supplier<Item> AMETHYST_ITEM = registerItem(AutoGeneratorType.AMETHYST, AMETHYST_BLOCK);
    public static final Supplier<Item> NETHERITE_ITEM = registerItem(AutoGeneratorType.NETHERITE, NETHERITE_BLOCK);

    public static final List<Supplier<AutoGenBlock>> ALL_BLOCKS = List.of(AUTO_BLOCK, STONE_BLOCK, COAL_BLOCK,
            IRON_BLOCK, COPPER_BLOCK, GOLD_BLOCK, DIAMOND_BLOCK, EMERALD_BLOCK, LAPIS_BLOCK,
            AMETHYST_BLOCK, NETHERITE_BLOCK);
    public static final List<Supplier<Item>> GENERATOR_ITEMS = List.of(AUTO_ITEM, STONE_ITEM, COAL_ITEM, IRON_ITEM,
            COPPER_ITEM, GOLD_ITEM, DIAMOND_ITEM, EMERALD_ITEM, LAPIS_ITEM, AMETHYST_ITEM, NETHERITE_ITEM);

    public static final Supplier<BlockEntityType<AutoGenBlockEntity>> AUTO_BE_TYPE = BLOCK_ENTITIES.register(
            "auto_generator", () -> new BlockEntityType<>(AutoGenBlockEntity::new,
                    ALL_BLOCKS.stream().map(Supplier::get).toArray(Block[]::new)));
    public static final Supplier<CreativeModeTab> CREATIVE_TAB = TABS.register("nexgens",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.nexgens"))
                    .icon(() -> new ItemStack(STONE_ITEM.get()))
                    .displayItems((parameters, output) -> GENERATOR_ITEMS.forEach(item -> output.accept(item.get()))).build());

    public static volatile AutoGeneratorSettings AUTO_SETTINGS = AutoGeneratorSettings.defaults();

    public NexGensNeoForge(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        modEventBus.addListener(this::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onFluidPlace);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onBreakBlock);
        LOGGER.info("NexGens 0.0.2-BETA initialized.");
    }

    public static Item itemFor(AutoGenBlock block) {
        return switch (block.generatorType()) {
            case LEGACY -> AUTO_ITEM.get();
            case STONE -> STONE_ITEM.get();
            case COAL -> COAL_ITEM.get();
            case IRON -> IRON_ITEM.get();
            case COPPER -> COPPER_ITEM.get();
            case GOLD -> GOLD_ITEM.get();
            case DIAMOND -> DIAMOND_ITEM.get();
            case EMERALD -> EMERALD_ITEM.get();
            case LAPIS -> LAPIS_ITEM.get();
            case AMETHYST -> AMETHYST_ITEM.get();
            case NETHERITE -> NETHERITE_ITEM.get();
        };
    }

    private void onServerStarted(ServerStartedEvent event) { reloadAll(); }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                AUTO_BE_TYPE.get(), (blockEntity, side) -> blockEntity.extractionHandler());
    }

    private void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        event.setNewState(GeneratorHooks.transform(serverLevel, event.getPos(),
                event.getOriginalState(), event.getNewState()));
    }

    private void onBreakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof AutoGenBlock)) return;
        Player player = event.getPlayer();
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof AutoGenBlockEntity generator)) {
            event.setCanceled(true);
            return;
        }
        boolean operator = player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && serverPlayer.hasPermissions(2);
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
        event.getDispatcher().register(Commands.literal("nexgens").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> {
                    reloadAll();
                    context.getSource().sendSuccess(() -> Component.literal("NexGens configuration reloaded."), true);
                    return 1;
                })));
    }

    public static void reloadAll() {
        GeneratorHooks.reload(FMLPaths.CONFIGDIR.get());
        AUTO_SETTINGS = AutoGeneratorConfigLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
    }
}

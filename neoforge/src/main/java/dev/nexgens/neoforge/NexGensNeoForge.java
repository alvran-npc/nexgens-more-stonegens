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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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
    private static Supplier<AutoGenBlock> registerBlock(AutoGeneratorType type) {
        return NexGensRegistrations.registerBlock(type);
    }

    private static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return NexGensRegistrations.registerItem(type, block);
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
    public static final List<Supplier<Item>> GENERATOR_ITEMS = List.of(AUTO_ITEM, STONE_ITEM, COAL_ITEM, IRON_ITEM, COPPER_ITEM,
            GOLD_ITEM, DIAMOND_ITEM, EMERALD_ITEM, LAPIS_ITEM, AMETHYST_ITEM, NETHERITE_ITEM);

    public static final Supplier<BlockEntityType<AutoGenBlockEntity>> AUTO_BE_TYPE = BLOCK_ENTITIES.register(
            "auto_generator", () -> NexGensRegistrations.createBlockEntityType(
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
        modEventBus.addListener(this::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onItemCrafted);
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

    private void onServerStarted(ServerStartedEvent event) {
        reloadAll();
        boolean recipeLoaded = event.getServer().getRecipeManager()
                .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
                .stream()
                .anyMatch(holder -> {
                    net.minecraft.world.item.crafting.CraftingRecipe recipe = holder.value();
                    net.minecraft.world.item.crafting.CraftingInput sample = createNetheriteRecipeTestInput();
                    return recipe.matches(sample, event.getServer().overworld())
                            && recipe.assemble(sample, event.getServer().registryAccess()).is(NETHERITE_ITEM.get());
                });
        if (recipeLoaded) {
            LOGGER.info("Netherite Auto Generator recipe loaded as a vanilla Crafting Table recipe.");
        } else {
            LOGGER.severe("Netherite Auto Generator Crafting Table recipe is missing or failed its test input. Check data/nexgens/recipe/netherite_auto_generator.json.");
        }
    }

    private static net.minecraft.world.item.crafting.CraftingInput createNetheriteRecipeTestInput() {
        return net.minecraft.world.item.crafting.CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.TINTED_GLASS),
                new ItemStack(Items.TINTED_GLASS),
                new ItemStack(Items.TINTED_GLASS),
                new ItemStack(Items.NETHERITE_BLOCK, 4),
                new ItemStack(DIAMOND_ITEM.get(), 2),
                new ItemStack(Items.NETHERITE_BLOCK, 4),
                new ItemStack(Items.OBSIDIAN),
                new ItemStack(Items.OBSIDIAN),
                new ItemStack(Items.OBSIDIAN)
        ));
    }

    /** Verifies the extra stack counts in a normal 3x3 Crafting Table matrix. */
    public static boolean hasNetheriteCraftingCounts(Container matrix) {
        return matrix != null && matrix.getContainerSize() == 9
                && matrix.getItem(0).is(Items.TINTED_GLASS)
                && matrix.getItem(1).is(Items.TINTED_GLASS)
                && matrix.getItem(2).is(Items.TINTED_GLASS)
                && isAtLeast(matrix.getItem(3), Items.NETHERITE_BLOCK, 4)
                && isAtLeast(matrix.getItem(4), DIAMOND_ITEM.get(), 2)
                && isAtLeast(matrix.getItem(5), Items.NETHERITE_BLOCK, 4)
                && matrix.getItem(6).is(Items.OBSIDIAN)
                && matrix.getItem(7).is(Items.OBSIDIAN)
                && matrix.getItem(8).is(Items.OBSIDIAN);
    }

    private static boolean isAtLeast(ItemStack stack, Item item, int count) {
        return stack.is(item) && stack.getCount() >= count;
    }

    /** NeoForge fires this while the crafting matrix still contains the full input stacks. */
    private void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!event.getCrafting().is(NETHERITE_ITEM.get())) return;
        Container matrix = event.getInventory();
        if (!hasNetheriteCraftingCounts(matrix)) {
            LOGGER.severe("A Netherite Auto Generator was crafted without the required counted ingredients; extra ingredients were not consumed.");
            return;
        }
        matrix.removeItem(3, 3); // vanilla consumes the fourth Netherite Block after this event
        matrix.removeItem(5, 3);
        matrix.removeItem(4, 1); // vanilla consumes the second Diamond Auto Generator after this event
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        NexGensItemCapabilities.register(event, AUTO_BE_TYPE.get());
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
        boolean operator = NexGensPermissions.isOperator(player);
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
        event.getDispatcher().register(Commands.literal("nexgens").requires(NexGensPermissions.commandPermission())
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

package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorBreakRules;
import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import dev.nexgens.common.NexGensFeatureSettings;
import dev.nexgens.common.NexGensFeatureSettingsLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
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
    public static volatile NexGensFeatureSettings FEATURE_SETTINGS = NexGensFeatureSettings.defaults();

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
        NeoForge.EVENT_BUS.addListener(this::onBlockDrops);
        NeoForge.EVENT_BUS.addListener(this::onSpawnerPlaced);
        NeoForge.EVENT_BUS.addListener(this::onSpawnerTooltip);
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        LOGGER.info("NexGens 0.0.3 initialized.");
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
        net.minecraft.world.item.crafting.CraftingInput sample = createNetheriteRecipeTestInput();
        boolean recipeLoaded = event.getServer().getRecipeManager()
                .getRecipeFor(
                        net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                        sample,
                        event.getServer().overworld())
                .map(holder -> holder.value()
                        .assemble(sample, event.getServer().registryAccess())
                        .is(NETHERITE_ITEM.get()))
                .orElse(false);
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
                new ItemStack(DIAMOND_ITEM.get()),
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
                && matrix.getItem(4).is(DIAMOND_ITEM.get())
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
        } else if (!privileged && generator.generatorType() == AutoGeneratorType.LEGACY
                && !AutoGeneratorBreakRules.canBreakWith(
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                                player.getMainHandItem().getItem()).toString())) {
            player.displayClientMessage(Component.literal("Requires an Iron Pickaxe or better."), true);
            event.setCanceled(true);
        } else if (!privileged && generator.generatorType() != AutoGeneratorType.LEGACY
                && !player.getMainHandItem().is(Items.DIAMOND_PICKAXE)) {
            player.displayClientMessage(Component.literal("Requires a Diamond Pickaxe."), true);
            event.setCanceled(true);
        }
    }

    private void onBlockDrops(BlockDropsEvent event) {
        NexGensFeatureSettings settings = FEATURE_SETTINGS;
        if (!settings.silkTouchSpawners() || !event.getState().is(Blocks.SPAWNER)) return;
        if (!(event.getBlockEntity() instanceof SpawnerBlockEntity spawner)) return;
        if (!(event.getBreaker() instanceof Player)) return;
        ItemStack tool = event.getTool();
        if (!tool.is(Items.NETHERITE_PICKAXE)) return;
        var silkTouch = event.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH);
        if (tool.getEnchantmentLevel(silkTouch) <= 0) return;

        CompoundTag data = spawner.saveCustomOnly(event.getLevel().registryAccess());
        ItemStack spawnerItem = new ItemStack(Items.SPAWNER);
        NexGensSpawnerItemData.set(spawnerItem, data);
        // Replace only a vanilla spawner item drop, if another drop hook inserted one.
        event.getDrops().removeIf(drop -> drop.getItem().is(Items.SPAWNER));
        event.getDrops().add(new ItemEntity(event.getLevel(), event.getPos().getX() + 0.5,
                event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, spawnerItem));
        if (!settings.silkTouchSpawnerExperience()) event.setDroppedExperience(0);
    }

    /**
     * Vanilla only copies spawner block-entity data from an item for operators.
     * Reapply only the validated entity type after normal placement so collected
     * spawners work for ordinary players without allowing arbitrary NBT injection.
     */
    private void onSpawnerPlaced(BlockEvent.EntityPlaceEvent event) {
        if (NexGensLevel.isClientSide(event.getLevel()) || !event.getPlacedBlock().is(Blocks.SPAWNER)) return;
        if (!(event.getEntity() instanceof Player player)) return;

        ItemStack heldSpawner = findSpawnerWithMobData(player);
        if (heldSpawner.isEmpty()) return;

        String mobId = NexGensSpawnerItemData.mobId(heldSpawner);
        EntityType<?> mobType = EntityType.byString(mobId).orElse(null);
        if (mobType == null) {
            LOGGER.warning("Spawner item contained unknown mob type '" + mobId + "'; using minecraft:pig.");
            mobType = EntityType.PIG;
        }

        if (event.getLevel().getBlockEntity(event.getPos()) instanceof SpawnerBlockEntity placedSpawner) {
            placedSpawner.setEntityId(mobType, event.getLevel().getRandom());
            placedSpawner.setChanged();
            // EntityPlaceEvent exposes LevelAccessor; the live player-placement path is a Level.
            if (event.getLevel() instanceof Level level) {
                level.sendBlockUpdated(event.getPos(), event.getPlacedBlock(),
                        event.getPlacedBlock(), Block.UPDATE_ALL);
            }
        }
    }

    private static ItemStack findSpawnerWithMobData(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(Items.SPAWNER) && mainHand.has(DataComponents.BLOCK_ENTITY_DATA)) return mainHand;
        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(Items.SPAWNER) && offHand.has(DataComponents.BLOCK_ENTITY_DATA)) return offHand;
        return ItemStack.EMPTY;
    }

    private void onSpawnerTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.SPAWNER) || !stack.has(DataComponents.BLOCK_ENTITY_DATA)) return;
        String mobId = NexGensSpawnerItemData.mobId(stack);
        Component mobName = EntityType.byString(mobId)
                .<Component>map(EntityType::getDescription)
                .orElseGet(() -> Component.literal(mobId));
        event.getToolTip().add(Component.translatable("tooltip.nexgens.spawner_mob", mobName));
    }

    private void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        NexGensFeatureSettings settings = FEATURE_SETTINGS;
        if (!settings.anvilRestoreEnabled()) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        var currentState = level.getBlockState(pos);
        boolean damaged = currentState.is(Blocks.DAMAGED_ANVIL);
        boolean chipped = currentState.is(Blocks.CHIPPED_ANVIL);
        if (!damaged && !chipped) return; // An undamaged anvil keeps vanilla behavior.

        Item repairItem = NexGensItems.resolveOrAir(settings.anvilRepairItem());
        if (repairItem == Items.AIR || !event.getItemStack().is(repairItem)) return;

        event.setCanceled(true);
        event.setCancellationResult(NexGensInteractionResults.sidedSuccess(NexGensLevel.isClientSide(level)));
        if (NexGensLevel.isClientSide(level)) return;

        Player player = event.getEntity();
        ItemStack repairStack = event.getItemStack();
        int required = settings.anvilItemsConsumedPerStage();
        if (!player.isCreative() && repairStack.getCount() < required) {
            player.displayClientMessage(Component.translatable("message.nexgens.anvil_restore_missing_item",
                    required, Component.translatable(repairItem.getDescriptionId())), true);
            return;
        }

        Block repairedBlock = damaged ? Blocks.CHIPPED_ANVIL : Blocks.ANVIL;
        var facing = currentState.getValue(AnvilBlock.FACING);
        level.setBlock(pos, repairedBlock.defaultBlockState().setValue(AnvilBlock.FACING, facing), Block.UPDATE_ALL);
        if (!player.isCreative()) repairStack.shrink(required);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.9,
                    pos.getZ() + 0.5, 8, 0.25, 0.15, 0.25, 0.04);
        }
        player.displayClientMessage(Component.translatable("message.nexgens.anvil_restored"), true);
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
        FEATURE_SETTINGS = NexGensFeatureSettingsLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
        if (NexGensItems.resolveOrAir(FEATURE_SETTINGS.anvilRepairItem()) == Items.AIR) {
            LOGGER.warning("Unknown anvil repair item '" + FEATURE_SETTINGS.anvilRepairItem()
                    + "'. Anvil restoration is inactive until the config item ID is corrected.");
        }
    }
}

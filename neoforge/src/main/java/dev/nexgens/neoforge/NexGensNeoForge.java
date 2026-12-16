package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorBreakRules;
import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import dev.nexgens.common.NexGensFeatureSettings;
import dev.nexgens.common.NexGensFeatureSettingsLoader;
import dev.nexgens.common.NexGensMachineSettings;
import dev.nexgens.common.NexGensMachineSettingsLoader;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.core.registries.BuiltInRegistries;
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
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final Supplier<MenuType<net.minecraft.world.inventory.ChestMenu>> POWER_CORE_MENU_TYPE =
            MENUS.register("power_core_menu", () -> new MenuType<>((id, inventory) ->
                    new net.minecraft.world.inventory.ChestMenu(resolvePowerCoreMenuType(), id, inventory,
                            new net.minecraft.world.SimpleContainer(9), 1), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<net.minecraft.world.inventory.ChestMenu>> GENERATOR_DASHBOARD_MENU_TYPE =
            MENUS.register("generator_dashboard", () -> new MenuType<>((id, inventory) ->
                    new net.minecraft.world.inventory.ChestMenu(resolveGeneratorDashboardMenuType(), id, inventory,
                            new net.minecraft.world.SimpleContainer(54), 6), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<net.minecraft.world.inventory.ChestMenu>> GENERATOR_STORAGE_MENU_TYPE =
            MENUS.register("generator_storage", () -> new MenuType<>((id, inventory) ->
                    new net.minecraft.world.inventory.ChestMenu(resolveGeneratorStorageMenuType(), id, inventory,
                            new net.minecraft.world.SimpleContainer(36), 4), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<net.minecraft.world.inventory.ChestMenu>> SMART_SPAWNER_MAIN_MENU_TYPE =
            MENUS.register("smart_spawner_main", () -> new MenuType<>((id, inventory) ->
                    new net.minecraft.world.inventory.ChestMenu(resolveSmartSpawnerMainMenuType(), id, inventory,
                            new net.minecraft.world.SimpleContainer(27), 3), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<net.minecraft.world.inventory.ChestMenu>> SMART_SPAWNER_STORAGE_MENU_TYPE =
            MENUS.register("smart_spawner_storage", () -> new MenuType<>((id, inventory) ->
                    new net.minecraft.world.inventory.ChestMenu(resolveSmartSpawnerStorageMenuType(), id, inventory,
                            new net.minecraft.world.SimpleContainer(54), 6), FeatureFlags.DEFAULT_FLAGS));
    private static MenuType<net.minecraft.world.inventory.ChestMenu> resolvePowerCoreMenuType() { return POWER_CORE_MENU_TYPE.get(); }
    private static MenuType<net.minecraft.world.inventory.ChestMenu> resolveGeneratorDashboardMenuType() { return GENERATOR_DASHBOARD_MENU_TYPE.get(); }
    private static MenuType<net.minecraft.world.inventory.ChestMenu> resolveGeneratorStorageMenuType() { return GENERATOR_STORAGE_MENU_TYPE.get(); }
    private static MenuType<net.minecraft.world.inventory.ChestMenu> resolveSmartSpawnerMainMenuType() { return SMART_SPAWNER_MAIN_MENU_TYPE.get(); }
    private static MenuType<net.minecraft.world.inventory.ChestMenu> resolveSmartSpawnerStorageMenuType() { return SMART_SPAWNER_STORAGE_MENU_TYPE.get(); }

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
    public static final Supplier<PowerCoreBlock> POWER_CORE_BLOCK = NexGensRegistrations.registerPowerCoreBlock();
    public static final Supplier<SmartSpawnerBlock> SMART_SPAWNER_BLOCK = NexGensRegistrations.registerSmartSpawnerBlock();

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
    public static final Supplier<Item> POWER_CORE_ITEM = NexGensRegistrations.registerPowerCoreItem(POWER_CORE_BLOCK);
    public static final Supplier<Item> POWER_LINKER_ITEM = NexGensRegistrations.registerPowerLinkerItem();
    public static final Supplier<Item> SMART_SPAWNER_ITEM = NexGensRegistrations.registerSmartSpawnerItem(SMART_SPAWNER_BLOCK);

    public static final List<Supplier<AutoGenBlock>> ALL_BLOCKS = List.of(AUTO_BLOCK, STONE_BLOCK, COAL_BLOCK,
            IRON_BLOCK, COPPER_BLOCK, GOLD_BLOCK, DIAMOND_BLOCK, EMERALD_BLOCK, LAPIS_BLOCK,
            AMETHYST_BLOCK, NETHERITE_BLOCK);
    public static final List<Supplier<Item>> GENERATOR_ITEMS = List.of(AUTO_ITEM, STONE_ITEM, COAL_ITEM, IRON_ITEM, COPPER_ITEM,
            GOLD_ITEM, DIAMOND_ITEM, EMERALD_ITEM, LAPIS_ITEM, AMETHYST_ITEM, NETHERITE_ITEM);

    public static final Supplier<BlockEntityType<AutoGenBlockEntity>> AUTO_BE_TYPE = BLOCK_ENTITIES.register(
            "auto_generator", () -> NexGensRegistrations.createBlockEntityType(
                    ALL_BLOCKS.stream().map(Supplier::get).toArray(Block[]::new)));
    public static final Supplier<BlockEntityType<PowerCoreBlockEntity>> POWER_CORE_BE_TYPE = BLOCK_ENTITIES.register(
            "power_core", () -> NexGensRegistrations.createPowerCoreBlockEntityType(POWER_CORE_BLOCK.get()));
    public static final Supplier<BlockEntityType<SmartSpawnerBlockEntity>> SMART_SPAWNER_BE_TYPE = BLOCK_ENTITIES.register(
            "smart_spawner", () -> NexGensRegistrations.createSmartSpawnerBlockEntityType(SMART_SPAWNER_BLOCK.get()));
    public static final Supplier<CreativeModeTab> CREATIVE_TAB = TABS.register("nexgens",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.nexgens"))
                    .icon(() -> new ItemStack(STONE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        GENERATOR_ITEMS.forEach(item -> output.accept(item.get()));
                        output.accept(POWER_CORE_ITEM.get());
                        output.accept(POWER_LINKER_ITEM.get());
                        output.accept(SMART_SPAWNER_ITEM.get());
                    }).build());

    public static volatile AutoGeneratorSettings AUTO_SETTINGS = AutoGeneratorSettings.defaults();
    public static volatile NexGensFeatureSettings FEATURE_SETTINGS = NexGensFeatureSettings.defaults();
    public static volatile NexGensMachineSettings MACHINE_SETTINGS = NexGensMachineSettings.defaults();

    public NexGensNeoForge(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
        MENUS.register(modEventBus);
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
        NeoForge.EVENT_BUS.addListener(this::onRightClickItem);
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
        if (event.getCrafting().is(SMART_SPAWNER_ITEM.get())) {
            Container ingredients = event.getInventory();
            for (int slot = 0; slot < ingredients.getContainerSize(); slot++) {
                ItemStack ingredient = ingredients.getItem(slot);
                if (ingredient.is(Items.SPAWNER)) {
                    NexGensSmartSpawnerItemData.setMobAndCount(event.getCrafting(), NexGensSpawnerItemData.mobId(ingredient), 1);
                    break;
                }
            }
            return;
        }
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
        NexGensItemCapabilities.register(event, AUTO_BE_TYPE.get(), POWER_CORE_BE_TYPE.get(), SMART_SPAWNER_BE_TYPE.get());
    }

    private void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        event.setNewState(GeneratorHooks.transform(serverLevel, event.getPos(),
                event.getOriginalState(), event.getNewState()));
    }

    private void onBreakBlock(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (event.getState().getBlock() instanceof SmartSpawnerBlock
                && event.getLevel().getBlockEntity(event.getPos()) instanceof SmartSpawnerBlockEntityCore smartSpawner) {
            boolean privileged = player.isCreative() || NexGensPermissions.isOperator(player);
            if (!privileged && !smartSpawner.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot break this Smart Spawner."), true);
                event.setCanceled(true);
            } else if (!privileged && !AutoGeneratorBreakRules.canBreakWith(
                    BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString())) {
                player.displayClientMessage(Component.literal("Requires an Iron Pickaxe or better."), true);
                event.setCanceled(true);
            }
            return;
        }
        if (event.getState().getBlock() instanceof PowerCoreBlock) {
            if (event.getLevel().getBlockEntity(event.getPos()) instanceof PowerCoreBlockEntity core) {
                if (!core.canAccess(player) && !player.isCreative()) {
                    player.displayClientMessage(Component.literal("You cannot break this Power Core."), true);
                    event.setCanceled(true);
                }
            }
            return;
        }
        if (!(event.getState().getBlock() instanceof AutoGenBlock)) return;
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
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel serverLevel) {
            generator.detachPowerCoreBeforeBreak(serverLevel);
        }
    }

    private void onBlockDrops(BlockDropsEvent event) {
        NexGensFeatureSettings settings = FEATURE_SETTINGS;
        if (event.getState().getBlock() instanceof PowerCoreBlock
                && event.getLevel() instanceof ServerLevel serverLevel
                && event.getBlockEntity() instanceof PowerCoreBlockEntity core) {
            core.unlinkAllLoadedGenerators(serverLevel);
            core.spillFuel(serverLevel);
        }
        if (event.getState().getBlock() instanceof SmartSpawnerBlock
                && event.getBlockEntity() instanceof SmartSpawnerBlockEntityCore smartSpawner
                && event.getLevel() instanceof ServerLevel serverLevel) {
            boolean keepContents = "KEEP_IN_ITEM".equals(MACHINE_SETTINGS.smartSpawnerDropContentsMode());
            ItemStack result = new ItemStack(SMART_SPAWNER_ITEM.get());
            CompoundTag data = keepContents
                    ? smartSpawner.saveCustomOnly(serverLevel.registryAccess())
                    : smartSpawner.createEmptyPortableTag();
            NexGensSmartSpawnerItemData.set(result, data);
            event.getDrops().clear();
            event.getDrops().add(new ItemEntity(serverLevel, event.getPos().getX() + 0.5,
                    event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, result));
            if (!keepContents) smartSpawner.spillContents(serverLevel);
            return;
        }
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
        // A spawner has exactly one portable vanilla minecraft:spawner result. Its native SpawnData
        // and the NexGens placement ID are normalized by the adapter; clear any other drop entries.
        event.getDrops().clear();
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
        if (mainHand.is(Items.SPAWNER) && (mainHand.has(DataComponents.CUSTOM_DATA) || mainHand.has(DataComponents.BLOCK_ENTITY_DATA))) return mainHand;
        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(Items.SPAWNER) && (offHand.has(DataComponents.CUSTOM_DATA) || offHand.has(DataComponents.BLOCK_ENTITY_DATA))) return offHand;
        return ItemStack.EMPTY;
    }

    private void onSpawnerTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.is(POWER_LINKER_ITEM.get())) {
            PowerLinkerData.Selection selection = PowerLinkerData.get(stack);
            if (selection == null) event.getToolTip().add(Component.literal("No Power Core selected").withStyle(net.minecraft.ChatFormatting.GRAY));
            else event.getToolTip().add(Component.literal("Power Core: " + selection.pos().getX() + ", " + selection.pos().getY() + ", " + selection.pos().getZ())
                    .withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        if (stack.is(AUTO_ITEM.get())) {
            CompoundTag portable = NexGensGeneratorItemData.get(stack);
            if (portable.contains("PowerCoreDimension")) {
                event.getToolTip().add(Component.literal("Power Core link saved")
                        .withStyle(net.minecraft.ChatFormatting.AQUA));
            } else {
                event.getToolTip().add(Component.literal("Power: Not linked")
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
        if (stack.is(SMART_SPAWNER_ITEM.get())) {
            CompoundTag smartData = NexGensSmartSpawnerItemData.get(stack);
            String mobId = NexGensNbtAccess.getString(smartData, "MobId", "minecraft:pig");
            final String selectedMob = mobId;
            Component name = EntityType.byString(selectedMob).<Component>map(EntityType::getDescription)
                    .orElseGet(() -> Component.literal(selectedMob));
            event.getToolTip().add(Component.literal("Mob Type: ").append(name));
            event.getToolTip().add(Component.literal("Spawner Count: " + Math.max(1, NexGensNbtAccess.getInt(smartData, "StackCount", 1))));
        }
        if (stack.is(Items.SPAWNER)
                && (stack.has(DataComponents.CUSTOM_DATA) || stack.has(DataComponents.BLOCK_ENTITY_DATA))) {
            // Older drops could carry both legacy block-entity data and a custom Mob Type line.
            // Normalize them to one vanilla spawner tooltip while retaining safe placement data.
            NexGensSpawnerItemData.normalize(stack);
            // Legacy item lore can already have been copied into the tooltip list before
            // this event runs. Strip only the duplicate NexGens line; vanilla keeps its mob line.
            event.getToolTip().removeIf(line -> line.getString().startsWith("Mob Type:"));
        }
    }

    private boolean handleSmartSpawnerStack(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof SmartSpawnerBlockEntityCore target)
                || !event.getItemStack().is(SMART_SPAWNER_ITEM.get())) return false;
        event.setCanceled(true);
        event.setCancellationResult(NexGensInteractionResults.sidedSuccess(event.getLevel().isClientSide()));
        if (event.getLevel().isClientSide()) return true;
        Player player = event.getEntity();
        if (!target.canAccess(player)) {
            player.displayClientMessage(Component.literal("You cannot access this Smart Spawner."), true);
            return true;
        }
        ItemStack held = event.getItemStack();
        CompoundTag itemData = NexGensSmartSpawnerItemData.get(held);
        String itemMob = NexGensNbtAccess.getString(itemData, "MobId", "minecraft:pig");
        int itemCount = Math.max(1, NexGensNbtAccess.getInt(itemData, "StackCount", 1));
        SmartSpawnerBlockEntity portable = new SmartSpawnerBlockEntity(target.getBlockPos(), target.getBlockState());
        portable.loadPortableData(itemData, event.getLevel().registryAccess());
        boolean carriesContents = portable.hasPortableContents();
        int availableCapacity = target.remainingStackCapacity();
        int acceptedPreview = Math.min(itemCount, availableCapacity);
        if (acceptedPreview <= 0 || (carriesContents && acceptedPreview < itemCount)
                || !target.canMergePortableContents(portable)) {
            player.displayClientMessage(Component.literal("Only Smart Spawners of the same mob type can be stacked. Stored contents must fit without loss."), true);
            return true;
        }
        int accepted = target.tryAddStack(itemMob, itemCount);
        if (accepted <= 0) {
            player.displayClientMessage(Component.literal("Only Smart Spawners of the same mob type can be stacked, up to the configured limit."), true);
            return true;
        }
        if (carriesContents && !target.mergePortableContents(portable)) {
            // Capacity and XP were checked before changing the stack count. This is a defensive
            // rollback in case runtime settings were changed between the checks.
            target.setStackCount(Math.max(1, target.stackCount() - accepted));
            player.displayClientMessage(Component.literal("The Smart Spawner contents could not be merged safely."), true);
            return true;
        }
        if (!player.isCreative()) {
            if (accepted >= itemCount) held.shrink(1);
            else NexGensSmartSpawnerItemData.setMobAndCount(held, itemMob, itemCount - accepted);
        }
        player.displayClientMessage(Component.literal("Added " + accepted + " " + itemMob + " spawner(s). Total: " + target.stackCount()), true);
        return true;
    }

    private boolean handlePowerLinker(PlayerInteractEvent.RightClickBlock event) {
        ItemStack linker = event.getItemStack();
        if (!linker.is(POWER_LINKER_ITEM.get())) return false;
        Level level = event.getLevel();
        Player player = event.getEntity();
        BlockPos clicked = event.getPos();
        if (level.isClientSide()) return true;
        if (level.getBlockEntity(clicked) instanceof PowerCoreBlockEntity core) {
            if (!core.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot access this Power Core."), true);
            } else {
                PowerLinkerData.set(linker, clicked, NexGensLevel.dimensionId(level));
                player.displayClientMessage(Component.literal("Power Core selected: " + clicked.getX() + ", "
                        + clicked.getY() + ", " + clicked.getZ()), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(NexGensInteractionResults.sidedSuccess(false));
            return true;
        }
        if (level.getBlockEntity(clicked) instanceof AutoGenBlockEntity generator) {
            if (!generator.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot access this generator."), true);
            } else if (player.isShiftKeyDown()) {
                if (level instanceof ServerLevel serverLevel) generator.unlinkPowerCore(serverLevel);
                player.displayClientMessage(Component.literal("Power Core link removed."), true);
            } else {
                PowerLinkerData.Selection selection = PowerLinkerData.get(linker);
                if (selection == null) {
                    player.displayClientMessage(Component.literal("Select a Power Core first."), true);
                } else if (!selection.dimension().equals(NexGensLevel.dimensionId(level))) {
                    player.displayClientMessage(Component.literal("Power Core and generator must be in the same dimension."), true);
                } else if (!(level instanceof ServerLevel serverLevel) || !serverLevel.hasChunkAt(selection.pos())) {
                    player.displayClientMessage(Component.literal("The selected Power Core chunk is not loaded."), true);
                } else if (!(serverLevel.getBlockEntity(selection.pos()) instanceof PowerCoreBlockEntity core)) {
                    player.displayClientMessage(Component.literal("The selected Power Core no longer exists."), true);
                    PowerLinkerData.clear(linker);
                } else if (!core.canAccess(player)) {
                    player.displayClientMessage(Component.literal("You cannot access the selected Power Core."), true);
                } else if (generator.linkToPowerCore(serverLevel, selection.pos(), selection.dimension(), core)) {
                    player.displayClientMessage(Component.literal("Generator linked to Power Core."), true);
                } else {
                    player.displayClientMessage(Component.literal("Could not link: maximum links or distance limit reached."), true);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(NexGensInteractionResults.sidedSuccess(false));
            return true;
        }
        player.displayClientMessage(Component.literal("Use the Power Linker on a Power Core or Auto Generator."), true);
        event.setCanceled(true);
        event.setCancellationResult(NexGensInteractionResults.sidedSuccess(false));
        return true;
    }

    private void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (stack.is(POWER_LINKER_ITEM.get()) && player.isShiftKeyDown()) {
            PowerLinkerData.clear(stack);
            if (!event.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("Power Core selection cleared."), true);
            }
            event.setCanceled(true);
        }
    }

    private void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (handleSmartSpawnerStack(event)) return;
        if (handlePowerLinker(event)) return;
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
                }))
                .then(Commands.literal("give")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("item", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                List.of("power_core", "power_linker", "smart_spawner"), builder))
                                        .executes(context -> giveAdminItem(
                                                EntityArgument.getPlayer(context, "player"),
                                                StringArgumentType.getString(context, "item"), "minecraft:pig", 1,
                                                context.getSource()))
                                        .then(Commands.argument("mob", StringArgumentType.word())
                                                .executes(context -> giveAdminItem(
                                                        EntityArgument.getPlayer(context, "player"),
                                                        StringArgumentType.getString(context, "item"),
                                                        StringArgumentType.getString(context, "mob"), 1,
                                                        context.getSource()))
                                                .then(Commands.argument("stack", IntegerArgumentType.integer(1, 1000000))
                                                        .executes(context -> giveAdminItem(
                                                                EntityArgument.getPlayer(context, "player"),
                                                                StringArgumentType.getString(context, "item"),
                                                                StringArgumentType.getString(context, "mob"),
                                                                IntegerArgumentType.getInteger(context, "stack"),
                                                                context.getSource()))))))));
    }

    private static int giveAdminItem(ServerPlayer target, String key, String mobId, int requestedStack,
                                     net.minecraft.commands.CommandSourceStack source) {
        ItemStack stack;
        switch (key) {
            case "power_core" -> stack = new ItemStack(POWER_CORE_ITEM.get());
            case "power_linker" -> stack = new ItemStack(POWER_LINKER_ITEM.get());
            case "smart_spawner" -> {
                stack = new ItemStack(SMART_SPAWNER_ITEM.get());
                EntityType<?> type = EntityType.byString(mobId).orElse(null);
                String safeMobId = type == null ? "minecraft:pig" : BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                int safeStack = Math.max(1, Math.min(MACHINE_SETTINGS.smartSpawnerMaxStack(), requestedStack));
                NexGensSmartSpawnerItemData.setMobAndCount(stack, safeMobId, safeStack);
                if (type == null) source.sendFailure(Component.literal("Unknown mob '" + mobId + "'; gave a Pig Smart Spawner instead."));
            }
            default -> {
                source.sendFailure(Component.literal("Unknown NexGens item. Use power_core, power_linker, or smart_spawner."));
                return 0;
            }
        }
        if (!target.addItem(stack)) target.drop(stack, false);
        source.sendSuccess(() -> Component.literal("Gave " + key + " to " + target.getName().getString() + "."), true);
        return 1;
    }

    public static void reloadAll() {
        GeneratorHooks.reload(FMLPaths.CONFIGDIR.get());
        AUTO_SETTINGS = AutoGeneratorConfigLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
        FEATURE_SETTINGS = NexGensFeatureSettingsLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
        MACHINE_SETTINGS = NexGensMachineSettingsLoader.load(FMLPaths.CONFIGDIR.get(), LOGGER::warning);
        if (NexGensItems.resolveOrAir(FEATURE_SETTINGS.anvilRepairItem()) == Items.AIR) {
            LOGGER.warning("Unknown anvil repair item '" + FEATURE_SETTINGS.anvilRepairItem()
                    + "'. Anvil restoration is inactive until the config item ID is corrected.");
        }
    }
}

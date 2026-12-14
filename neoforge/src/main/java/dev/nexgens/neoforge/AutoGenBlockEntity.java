package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import dev.nexgens.common.GeneratorDrop;
import dev.nexgens.common.GeneratorDecisionEngine;
import dev.nexgens.common.GeneratorKind;
import dev.nexgens.common.GeneratorSettings;
import dev.nexgens.common.OreEntry;
import dev.nexgens.common.ResourceDropResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.neoforged.neoforge.items.IItemHandler;

/** Persistent portable generator. All ticking and inventory mutation occurs on the server thread. */
public final class AutoGenBlockEntity extends BlockEntity implements WorldlyContainer {
    public enum Mode { COBBLE, NETHER }

    private final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    private final List<ItemStack> pending = new ArrayList<>();
    private UUID ownerId;
    private String ownerName = "Unknown";
    private Mode mode = Mode.COBBLE;
    private int tickCounter;
    private boolean storageFull;

    public AutoGenBlockEntity(BlockPos pos, BlockState state) {
        super(NexGensNeoForge.AUTO_BE_TYPE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoGenBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || level.isClientSide) return;
        entity.serverTick(serverLevel);
    }

    private void serverTick(ServerLevel serverLevel) {
        AutoGeneratorSettings config = NexGensNeoForge.AUTO_SETTINGS;
        if (!config.enabled()) {
            storageFull = false;
            return;
        }
        if (!isPendingEmpty()) {
            processPending(serverLevel);
            return;
        }
        int requiredInterval = productionIntervalTicks(config);
        if (++tickCounter < requiredInterval) return;
        tickCounter = 0;
        generatePending(serverLevel, config);
        processPending(serverLevel);
    }

    private int productionIntervalTicks(AutoGeneratorSettings config) {
        AutoGeneratorType type = generatorType();
        return type.isSpecialized() ? type.productionIntervalTicks() : config.intervalTicks();
    }

    private void generatePending(ServerLevel level, AutoGeneratorSettings config) {
        AutoGeneratorType generatorType = ((AutoGenBlock) getBlockState().getBlock()).generatorType();
        if (generatorType.isSpecialized()) {
            generateSpecializedPending(level, config, generatorType);
            return;
        }
        int playerLevel = resolveOwnerLevel(level, config);
        GeneratorSettings fluid = GeneratorHooks.currentSettings();
        GeneratorKind kind = mode == Mode.COBBLE ? GeneratorKind.OVERWORLD : GeneratorKind.NETHER;
        Optional<OreEntry> selected = GeneratorDecisionEngine.chooseOre(
                kind, playerLevel, fluid, level.random.nextDouble(), level.random.nextDouble());

        BlockState resultState = (mode == Mode.COBBLE ? Blocks.COBBLESTONE : Blocks.BASALT).defaultBlockState();
        if (selected.isPresent()) {
            ResourceLocation id = ResourceLocation.tryParse(selected.get().blockId());
            if (id != null && BuiltInRegistries.BLOCK.getOptional(id).isPresent()) {
                if (kind == GeneratorKind.OVERWORLD && fluid.useDeepslateVariants() && worldPosition.getY() < 0) {
                    ResourceLocation deep = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "deepslate_" + id.getPath());
                    if (BuiltInRegistries.BLOCK.getOptional(deep).isPresent()) id = deep;
                }
                resultState = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow().defaultBlockState();
            }
        }

        List<ItemStack> drops;
        if (config.outputMode() == AutoGeneratorSettings.OutputMode.LOOT) {
            ItemStack tool = createFortuneTool(level, config.fortuneLevel());
            ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
            drops = Block.getDrops(resultState, level, worldPosition, null, owner, tool);
        } else {
            ItemStack resourceOutput = createResourceOutput(resultState, selected);
            drops = resourceOutput.isEmpty() ? List.of() : List.of(resourceOutput);
        }

        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) pending.add(drop.copy());
        }
        setChanged();
    }

    /** Generates the fixed resource pool belonging to the placed Auto Generator variant. */
    private void generateSpecializedPending(ServerLevel level, AutoGeneratorSettings config, AutoGeneratorType type) {
        GeneratorDrop selected = type.chooseDrop(new java.util.Random(level.random.nextLong()));
        if (selected == null) return;
        ResourceLocation id = ResourceLocation.tryParse(selected.itemId());
        if (id == null) return;
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || item == Items.AIR) return;
        ItemStack output = new ItemStack(item, selected.count());
        List<ItemStack> drops = List.of(output);

        if (config.outputMode() == AutoGeneratorSettings.OutputMode.LOOT) {
            Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block != null && block.asItem() == item) {
                ItemStack tool = createFortuneTool(level, config.fortuneLevel());
                ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
                drops = Block.getDrops(block.defaultBlockState(), level, worldPosition, null, owner, tool);
            }
        }
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) pending.add(drop.copy());
        }
        setChanged();
    }

    /** BLOCK mode outputs a vanilla resource item; unknown modded ores keep their block item. */
    private static ItemStack createResourceOutput(BlockState resultState, Optional<OreEntry> selected) {
        if (selected.isPresent()) {
            Optional<ResourceDropResolver.ResourceDrop> resource =
                    ResourceDropResolver.resolve(selected.get().blockId());
            if (resource.isPresent()) {
                ResourceDropResolver.ResourceDrop drop = resource.orElseThrow();
                ResourceLocation itemId = ResourceLocation.tryParse(drop.itemId());
                if (itemId != null) {
                    var item = BuiltInRegistries.ITEM.getOptional(itemId);
                    if (item.isPresent()) return new ItemStack(item.orElseThrow(), drop.count());
                }
            }
        }

        Item item = resultState.getBlock().asItem();
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static ItemStack createFortuneTool(ServerLevel level, int fortune) {
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        if (fortune <= 0) return tool;
        try {
            Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.FORTUNE);
            tool.enchant(holder, fortune);
        } catch (RuntimeException ignored) {
            // Loot remains valid without Fortune if the registry entry is unexpectedly unavailable.
        }
        return tool;
    }

    private int resolveOwnerLevel(ServerLevel level, AutoGeneratorSettings config) {
        if (ownerId != null) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) return Math.max(0, owner.experienceLevel);
        }
        if (config.ownerOfflineFallback() == AutoGeneratorSettings.OwnerOfflineFallback.LEVEL_ZERO) return 0;
        double radius = GeneratorHooks.currentSettings().playerSearchRadius();
        ServerPlayer nearest = GeneratorHooks.nearestPlayerIncludingAllGameModes(level, worldPosition, radius);
        return nearest == null ? 0 : Math.max(0, nearest.experienceLevel);
    }

    private void processPending(ServerLevel level) {
        storageFull = false;
        while (!pending.isEmpty()) {
            ItemStack stack = pending.get(0);
            insertIntoExternalContainer(level, stack);
            insertIntoInternalStorage(stack);
            if (!stack.isEmpty()) {
                storageFull = true;
                setChanged();
                return;
            }
            pending.remove(0);
        }
        setChanged();
    }

    /** Uses the NeoForge item-handler capability first and falls back to vanilla containers. */
    protected void insertIntoExternalContainer(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) return;
        BlockPos below = worldPosition.below();
        if (!level.hasChunkAt(below)) return;
        IItemHandler handler = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                below, net.minecraft.core.Direction.UP);
        if (handler == null) {
            insertIntoVanillaContainer(level, stack);
            return;
        }

        int originalCount = stack.getCount();
        ItemStack simulatedRemainder = stack.copy();
        int simulatedAccepted = 0;
        for (int slot = 0; slot < handler.getSlots() && !simulatedRemainder.isEmpty(); slot++) {
            ItemStack next = handler.insertItem(slot, simulatedRemainder.copy(), true);
            if (next == null) continue;
            int accepted = Math.max(0, simulatedRemainder.getCount() - next.getCount());
            if (accepted > 0) {
                simulatedAccepted += accepted;
                simulatedRemainder.shrink(accepted);
            }
        }
        if (simulatedAccepted <= 0) return;

        int leftToCommit = Math.min(originalCount, simulatedAccepted);
        int actuallyInserted = 0;
        for (int slot = 0; slot < handler.getSlots() && leftToCommit > 0; slot++) {
            ItemStack offered = stack.copyWithCount(leftToCommit);
            ItemStack simulatedResult = handler.insertItem(slot, offered.copy(), true);
            if (simulatedResult == null) continue;
            int thisSlot = Math.max(0, offered.getCount() - simulatedResult.getCount());
            if (thisSlot <= 0) continue;
            ItemStack remainder = handler.insertItem(slot, offered.copyWithCount(thisSlot), false);
            // A null return violates IItemHandler's contract; treat it as no insertion
            // rather than assuming the offered stack was consumed.
            if (remainder == null) continue;
            int committed = Math.max(0, thisSlot - remainder.getCount());
            committed = Math.min(committed, leftToCommit);
            if (committed > 0) {
                actuallyInserted += committed;
                leftToCommit -= committed;
            }
        }
        if (actuallyInserted > 0) stack.shrink(Math.min(stack.getCount(), actuallyInserted));
    }

    /** Simulated plan for vanilla containers without a NeoForge item-handler capability. */
    protected void insertIntoVanillaContainer(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) return;
        BlockPos below = worldPosition.below();
        if (!level.hasChunkAt(below)) return;
        if (!(level.getBlockEntity(below) instanceof Container target)) return;

        net.minecraft.core.Direction face = net.minecraft.core.Direction.UP;
        int[] sidedSlots = target instanceof WorldlyContainer sided ? sided.getSlotsForFace(face) : null;
        ItemStack[] before = new ItemStack[target.getContainerSize()];
        ItemStack[] planned = new ItemStack[target.getContainerSize()];
        for (int slot = 0; slot < planned.length; slot++) {
            before[slot] = target.getItem(slot).copy();
            planned[slot] = before[slot].copy();
        }
        int remaining = stack.getCount();
        for (int slot = 0; slot < planned.length && remaining > 0; slot++) {
            if (sidedSlots != null && !containsSlot(sidedSlots, slot)) continue;
            if (!target.canPlaceItem(slot, stack)) continue;
            if (target instanceof WorldlyContainer sided
                    && !sided.canPlaceItemThroughFace(slot, stack, face)) continue;
            ItemStack existing = planned[slot];
            if (existing.isEmpty()) {
                int accepted = Math.min(remaining,
                        Math.min(stack.getMaxStackSize(), target.getMaxStackSize(stack)));
                if (accepted > 0) planned[slot] = stack.copyWithCount(accepted);
                remaining -= accepted;
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int capacity = Math.min(existing.getMaxStackSize(), target.getMaxStackSize(existing))
                        - existing.getCount();
                int accepted = Math.min(remaining, Math.max(0, capacity));
                if (accepted > 0) existing.grow(accepted);
                remaining -= accepted;
            }
        }

        int simulatedInsert = stack.getCount() - remaining;
        if (simulatedInsert <= 0) return;
        for (int slot = 0; slot < planned.length; slot++) {
            if (!ItemStack.matches(before[slot], planned[slot])) target.setItem(slot, planned[slot]);
        }

        int committed = 0;
        for (int slot = 0; slot < planned.length; slot++) {
            ItemStack after = target.getItem(slot);
            if (before[slot].isEmpty()) {
                if (!after.isEmpty() && ItemStack.isSameItemSameComponents(after, stack)) {
                    committed += after.getCount();
                }
            } else if (ItemStack.isSameItemSameComponents(before[slot], stack)
                    && ItemStack.isSameItemSameComponents(after, stack)) {
                committed += Math.max(0, after.getCount() - before[slot].getCount());
            }
        }
        committed = Math.min(stack.getCount(), Math.min(simulatedInsert, committed));
        if (committed > 0) {
            target.setChanged();
            stack.shrink(committed);
        }
    }

    private static boolean containsSlot(int[] slots, int target) {
        for (int slot : slots) if (slot == target) return true;
        return false;
    }

    private void insertIntoInternalStorage(ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack[] planned = new ItemStack[items.size()];
        for (int slot = 0; slot < planned.length; slot++) planned[slot] = items.get(slot).copy();
        int remaining = stack.getCount();
        for (int slot = 0; slot < planned.length && remaining > 0; slot++) {
            ItemStack existing = planned[slot];
            if (existing.isEmpty()) {
                int accepted = Math.min(remaining, stack.getMaxStackSize());
                planned[slot] = stack.copyWithCount(accepted);
                remaining -= accepted;
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int accepted = Math.min(remaining, Math.max(0, existing.getMaxStackSize() - existing.getCount()));
                if (accepted > 0) existing.grow(accepted);
                remaining -= accepted;
            }
        }
        int inserted = stack.getCount() - remaining;
        if (inserted <= 0) return;
        for (int slot = 0; slot < planned.length; slot++) {
            if (!ItemStack.matches(items.get(slot), planned[slot])) items.set(slot, planned[slot]);
        }
        stack.shrink(inserted);
        setChanged();
    }

    /** Drops both buffered inventory and not-yet-inserted output when the block is broken. */
    public void spillContents(Level targetLevel) {
        if (!(targetLevel instanceof ServerLevel serverLevel)
                || !serverLevel.getServer().isSameThread()) return;
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty()) {
                Block.popResource(targetLevel, worldPosition, stack.copy());
                items.set(slot, ItemStack.EMPTY);
            }
        }
        for (ItemStack stack : pending) {
            if (!stack.isEmpty()) Block.popResource(targetLevel, worldPosition, stack.copy());
        }
        pending.clear();
        setChanged();
    }

    private boolean isPendingEmpty() { return pending.isEmpty(); }

    public void applyPortableData(CompoundTag tag) {
        if (!canMutateInventory()) return;
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException ignored) {
            mode = Mode.COBBLE;
        }
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        if (ownerName.isBlank()) ownerName = "Unknown";
        setChanged();
    }

    public void setOwner(Player player) {
        if (!canMutateInventory()) return;
        ownerId = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
    }

    public UUID ownerId() { return ownerId; }
    public String ownerName() { return ownerName; }
    public Mode mode() { return mode; }
    public AutoGeneratorType generatorType() {
        return getBlockState().getBlock() instanceof AutoGenBlock block ? block.generatorType() : AutoGeneratorType.LEGACY;
    }
    public void toggleMode() {
        if (!canMutateInventory() || generatorType().isSpecialized()) return;
        mode = mode == Mode.COBBLE ? Mode.NETHER : Mode.COBBLE;
        tickCounter = 0;
        setChanged();
    }
    public String status() { return !NexGensNeoForge.AUTO_SETTINGS.enabled() ? "Disabled" : storageFull ? "Storage Full" : "Running"; }
    public int ownerLevelForDisplay() {
        if (level instanceof ServerLevel serverLevel) return resolveOwnerLevel(serverLevel, NexGensNeoForge.AUTO_SETTINGS);
        return 0;
    }
    public double chanceForDisplay() {
        GeneratorSettings fluid = GeneratorHooks.currentSettings();
        int currentLevel = ownerLevelForDisplay();
        return (mode == Mode.COBBLE ? fluid.overworldChance() : fluid.netherChance()).chanceAtLevel(currentLevel);
    }
    public int intervalTicks() { return productionIntervalTicks(NexGensNeoForge.AUTO_SETTINGS); }
    public double intervalSeconds() { return intervalTicks() / 20.0D; }
    public boolean canAccess(Player player) {
        if (NexGensNeoForge.AUTO_SETTINGS.accessMode() == AutoGeneratorSettings.AccessMode.EVERYONE) return true;
        return (player instanceof ServerPlayer serverPlayer && serverPlayer.hasPermissions(2))
                || (ownerId != null && ownerId.equals(player.getUUID()));
    }

    public void openDashboard(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new DashboardMenu(id, inventory, new DashboardContainer(this, viewer)),
                Component.literal(generatorType().displayName())));
    }

    public void openStorage(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new StorageMenu(id, inventory, new StorageViewContainer(this, viewer)),
                Component.literal("Generator Storage")));
    }

    /** Dashboard buttons are actions, never transferable item stacks. */
    private static final class DashboardMenu extends ChestMenu {
        DashboardMenu(int id, Inventory inventory, Container container) {
            super(MenuType.GENERIC_9x6, id, inventory, container, 6);
        }

        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return false; }
    }

    /** Storage permits taking real storage contents but never shift-click insertion. */
    private static final class StorageMenu extends ChestMenu {
        StorageMenu(int id, Inventory inventory, Container container) {
            super(MenuType.GENERIC_9x4, id, inventory, container, 4);
        }

        @Override public ItemStack quickMoveStack(Player player, int index) {
            if (index < 0 || index >= 27) return ItemStack.EMPTY;
            return super.quickMoveStack(player, index);
        }

        @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            int index = this.slots.indexOf(slot);
            if (index >= 27 && index < 36) return false;
            return super.canTakeItemForPickAll(stack, slot);
        }
    }

    private static final class DashboardContainer implements net.minecraft.world.Container {
        private final AutoGenBlockEntity generator;
        private final Player viewer;
        DashboardContainer(AutoGenBlockEntity generator, Player viewer) { this.generator = generator; this.viewer = viewer; }
        @Override public int getContainerSize() { return 54; }
        @Override public boolean isEmpty() { return false; }
        @Override public ItemStack getItem(int slot) {
            return switch (slot) {
                case 4 -> named(Items.NETHER_STAR, "Generator console", ChatFormatting.AQUA,
                        "Automated resource production", "A portable resource generator", "Choose an action below");
                case 20 -> named(Items.PLAYER_HEAD, "Owner: " + generator.ownerName, ChatFormatting.GOLD,
                        "The player who placed this generator");
                case 22 -> named(generator.generatorType().isSpecialized() ? Items.CHEST : Items.EXPERIENCE_BOTTLE,
                        generator.generatorType().isSpecialized() ? "Generator: " + generator.generatorType().displayName()
                                : "Owner level: " + generator.ownerLevelForDisplay(), ChatFormatting.GREEN,
                        generator.generatorType().isSpecialized() ? "This generator produces its own resource pool"
                                : "Owner level drives ore chance; XP is never consumed");
                case 24 -> generator.generatorType().isSpecialized()
                        ? named(Items.HOPPER, "Output: " + generator.generatorType().displayName(), ChatFormatting.LIGHT_PURPLE,
                                "Resource output is selected automatically")
                        : named(Items.BLAZE_POWDER,
                                String.format(java.util.Locale.ROOT, "Ore chance: %.1f%%", generator.chanceForDisplay()),
                                ChatFormatting.LIGHT_PURPLE, "Based on the owner's XP level; XP is never consumed");
                case 26 -> named(Items.CLOCK,
                        String.format(java.util.Locale.ROOT, "Production time: %.0f seconds", generator.intervalSeconds()),
                        ChatFormatting.YELLOW,
                        String.format(java.util.Locale.ROOT, "One output every %.0f seconds", generator.intervalSeconds()));
                case 31 -> statusIcon(generator.status());
                case 47 -> generator.generatorType().isSpecialized()
                        ? named(BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(generator.generatorType().coreBlockId()))
                                        .map(Block::asItem).orElse(Items.STONE),
                                generator.generatorType().displayName(), ChatFormatting.AQUA,
                                "Fixed generator type", "Output is stored below")
                        : named(generator.mode == Mode.COBBLE ? Items.STONE_PICKAXE : Items.SOUL_LANTERN,
                                "Switch mode: " + (generator.mode == Mode.COBBLE ? "Cobble" : "Nether"),
                                ChatFormatting.AQUA, "Click to change the generator mode");
                case 49 -> named(Items.BARREL, "Open generator storage", ChatFormatting.GREEN,
                        "View and collect generated resources", "Items cannot be inserted into this storage");
                case 51 -> named(Items.BARRIER, "Close", ChatFormatting.RED,
                        "Close the generator interface");
                default -> dashboardPane(slot);
            };
        }

        private ItemStack statusIcon(String status) {
            return switch (status) {
                case "Storage Full" -> named(Items.RED_CONCRETE, "Status: Storage full", ChatFormatting.RED,
                        "Output is paused until space becomes available");
                case "Disabled" -> named(Items.GRAY_CONCRETE, "Status: Disabled", ChatFormatting.GRAY,
                        "The generator is disabled in configuration");
                default -> named(Items.LIME_CONCRETE, "Status: Running", ChatFormatting.GREEN,
                        "The generator is producing resources");
            };
        }

        private ItemStack dashboardPane(int slot) {
            int row = slot / 9;
            int column = slot % 9;
            Item item;
            ChatFormatting tint;
            if (row == 0 || row == 5) {
                item = column % 2 == 0 ? Items.CYAN_STAINED_GLASS_PANE : Items.LIGHT_BLUE_STAINED_GLASS_PANE;
                tint = ChatFormatting.AQUA;
            } else if (column == 0 || column == 8) {
                item = Items.PURPLE_STAINED_GLASS_PANE;
                tint = ChatFormatting.DARK_PURPLE;
            } else {
                item = Items.GRAY_STAINED_GLASS_PANE;
                tint = ChatFormatting.DARK_GRAY;
            }
            return named(item, " ", tint, " ");
        }
        @Override public ItemStack removeItem(int slot, int amount) { if (amount > 0) click(slot); return ItemStack.EMPTY; }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }
        private void click(int slot) {
            if (amountlessInvalid() || !generator.canAccess(viewer)) return;
            if (slot == 47 && !generator.generatorType().isSpecialized()) {
                generator.toggleMode();
                generator.openDashboard(viewer);
            } else if (slot == 49) generator.openStorage(viewer);
            else if (slot == 51) viewer.closeContainer();
        }
        private boolean amountlessInvalid() { return generator.isRemoved() || viewer.level() != generator.level; }
        @Override public void setItem(int slot, ItemStack stack) { }
        @Override public void setChanged() { }
        @Override public boolean stillValid(Player player) { return !generator.isRemoved() && generator.canAccess(player) && Container.stillValidBlockEntity(generator, player); }
        @Override public void clearContent() { }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    }

    private static final class StorageViewContainer implements net.minecraft.world.Container {
        private final AutoGenBlockEntity generator;
        private final Player viewer;
        StorageViewContainer(AutoGenBlockEntity generator, Player viewer) { this.generator = generator; this.viewer = viewer; }
        @Override public int getContainerSize() { return 36; }
        @Override public boolean isEmpty() { return generator.isEmpty(); }
        @Override public ItemStack getItem(int slot) {
            if (slot >= 0 && slot < 27) return generator.getItem(slot);
            if (slot == 31) return named(Items.ARROW, "Back to generator", ChatFormatting.AQUA,
                    "Return to the generator dashboard");
            return named((slot % 2 == 0) ? Items.CYAN_STAINED_GLASS_PANE : Items.GRAY_STAINED_GLASS_PANE,
                    " ", ChatFormatting.DARK_GRAY, "Generator storage is take-only");
        }
        @Override public ItemStack removeItem(int slot, int amount) {
            if (slot == 31) { if (amount > 0) generator.openDashboard(viewer); return ItemStack.EMPTY; }
            if (slot >= 0 && slot < 27) return generator.removeItem(slot, amount);
            return ItemStack.EMPTY;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) {
            if (slot >= 0 && slot < 27) return generator.removeItemNoUpdate(slot);
            return ItemStack.EMPTY;
        }
        @Override public void setItem(int slot, ItemStack stack) {
            if (slot < 0 || slot >= 27) return;
            ItemStack current = generator.getItem(slot);
            if (stack.isEmpty()) {
                generator.setItem(slot, ItemStack.EMPTY);
            } else if (!current.isEmpty()
                    && ItemStack.isSameItemSameComponents(current, stack)
                    && stack.getCount() <= current.getCount()) {
                generator.setItem(slot, stack.copy());
            }
        }
        @Override public void setChanged() { generator.setChanged(); }
        @Override public boolean stillValid(Player player) { return !generator.isRemoved() && generator.canAccess(player) && Container.stillValidBlockEntity(generator, player); }
        @Override public void clearContent() { }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    }

    private static ItemStack named(Item item, String name, ChatFormatting color, String... loreLines) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(style -> style.withColor(color).withItalic(false).withBold(false)));
        if (loreLines.length > 0) {
            List<Component> lore = new ArrayList<>(loreLines.length);
            for (String line : loreLines) {
                lore.add(Component.literal(line).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false).withBold(false)));
            }
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Mode", mode.name());
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putString("OwnerName", ownerName);
        tag.putInt("TickCounter", tickCounter);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        ListTag pendingTag = new ListTag();
        for (ItemStack stack : pending) pendingTag.add(stack.save(registries));
        tag.put("PendingDrops", pendingTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        try { mode = Mode.valueOf(tag.getString("Mode")); } catch (IllegalArgumentException ignored) { mode = Mode.COBBLE; }
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        if (ownerName.isBlank()) ownerName = "Unknown";
        tickCounter = Math.max(0, tag.getInt("TickCounter"));
        ContainerHelper.loadAllItems(tag, items, registries);
        pending.clear();
        if (tag.contains("PendingDrops", CompoundTag.TAG_LIST)) {
            ListTag pendingTag = tag.getList("PendingDrops", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < pendingTag.size(); i++) {
                ItemStack.parse(registries, pendingTag.getCompound(i)).ifPresent(pending::add);
            }
        }
    }

    /** Extraction-only NeoForge capability for hoppers and compatible automation. */
    public IItemHandler extractionHandler() {
        return new IItemHandler() {
            @Override public int getSlots() { return items.size(); }

            @Override public ItemStack getStackInSlot(int slot) {
                if (!canReadInventory() || slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
                return items.get(slot).copy();
            }

            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!canReadInventory() || slot < 0 || slot >= items.size() || amount <= 0) return ItemStack.EMPTY;
                ItemStack existing = items.get(slot);
                if (existing.isEmpty()) return ItemStack.EMPTY;
                int extracted = Math.min(amount, existing.getCount());
                ItemStack result = existing.copyWithCount(extracted);
                if (!simulate) {
                    if (!canMutateInventory()) return ItemStack.EMPTY;
                    existing.shrink(extracted);
                    if (existing.isEmpty()) items.set(slot, ItemStack.EMPTY);
                    setChanged();
                }
                return result;
            }

            @Override public int getSlotLimit(int slot) {
                return slot < 0 || slot >= items.size() ? 0 : 64;
            }

            @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        };
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() {
        if (!canReadInventory()) return true;
        for (ItemStack stack : items) if (!stack.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) {
        return !canReadInventory() || slot < 0 || slot >= items.size() ? ItemStack.EMPTY : items.get(slot);
    }
    private boolean canReadInventory() {
        return level instanceof ServerLevel serverLevel && serverLevel.getServer().isSameThread();
    }

    private boolean canMutateInventory() {
        return canReadInventory();
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        if (!canMutateInventory() || slot < 0 || slot >= items.size() || amount <= 0) return ItemStack.EMPTY;
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (!canMutateInventory() || slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
        ItemStack result = ContainerHelper.takeItem(items, slot);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (!canMutateInventory() || slot < 0 || slot >= items.size()) return;
        ItemStack current = items.get(slot);
        // Container#setItem is also used by menu code. Restrict it to extraction
        // bookkeeping so no player, hopper, or mod can use it to insert new items.
        if (stack.isEmpty()) {
            if (!current.isEmpty()) {
                items.set(slot, ItemStack.EMPTY);
                setChanged();
            }
        } else if (!current.isEmpty()
                && ItemStack.isSameItemSameComponents(current, stack)
                && stack.getCount() <= current.getCount()) {
            items.set(slot, stack.copy());
            setChanged();
        }
    }
    @Override public void setChanged() { super.setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() {
        if (!canMutateInventory()) return;
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        setChanged();
    }
    @Override public int[] getSlotsForFace(net.minecraft.core.Direction side) { int[] slots = new int[items.size()]; for (int i=0;i<slots.length;i++) slots[i]=i; return slots; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction side) { return slot >= 0 && slot < items.size() && !stack.isEmpty(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
}

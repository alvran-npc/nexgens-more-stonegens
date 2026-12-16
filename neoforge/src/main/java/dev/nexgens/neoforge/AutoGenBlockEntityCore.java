package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import dev.nexgens.common.GeneratorDrop;
import dev.nexgens.common.GeneratorDecisionEngine;
import dev.nexgens.common.GeneratorKind;
import dev.nexgens.common.GeneratorSettings;
import dev.nexgens.common.NexGensMachineSettings;
import dev.nexgens.common.OreEntry;
import dev.nexgens.common.ResourceDropResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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

/** Shared portable generator logic. Version-specific subclasses provide persistence hooks. */
public abstract class AutoGenBlockEntityCore extends BlockEntity implements WorldlyContainer {
    public enum Mode { COBBLE, NETHER }

    protected final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    protected final List<ItemStack> pending = new ArrayList<>();
    protected UUID ownerId;
    protected String ownerName = "Unknown";
    protected Mode mode = Mode.COBBLE;
    protected int tickCounter;
    protected int durability = NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability();
    protected double heat;
    protected int overheatTicksRemaining;
    protected BlockPos powerCorePos;
    protected String powerCoreDimension = "";
    private boolean storageFull;
    private boolean noPower;
    protected AutoGenBlockEntityCore(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected final void tickServer(ServerLevel serverLevel) {
        AutoGeneratorSettings config = NexGensNeoForge.AUTO_SETTINGS;
        if (!config.enabled() || isBroken()) {
            coolHeat();
            return;
        }
        if (overheatTicksRemaining > 0) {
            overheatTicksRemaining--;
            if ((overheatTicksRemaining % 10) == 0) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
                        worldPosition.getZ() + 0.5, 2, 0.18, 0.12, 0.18, 0.005);
            }
            if (overheatTicksRemaining == 0) heat = 0.0;
            setChanged();
            return;
        }
        if (!isPendingEmpty()) {
            processPending(serverLevel);
            if (storageFull) coolHeat();
            return;
        }
        int requiredInterval = productionIntervalTicks(config);
        if (++tickCounter < requiredInterval) return;
        tickCounter = 0;

        if (requiresPower() && !requestPower(serverLevel)) {
            noPower = true;
            coolHeat();
            return;
        }
        noPower = false;
        generatePending(serverLevel, config);
        if (!isNetheriteVariant()) durability = Math.max(0, durability - 1);
        if (overheatingEnabled()) {
            heat = Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxHeat(),
                    heat + NexGensNeoForge.MACHINE_SETTINGS.heatPerCycle());
            if (heat >= NexGensNeoForge.MACHINE_SETTINGS.maxHeat()) {
                overheatTicksRemaining = NexGensNeoForge.MACHINE_SETTINGS.overheatTicks();
                heat = 0.0;
            }
        }
        setChanged();
        processPending(serverLevel);
    }

    private boolean requiresPower() {
        return NexGensNeoForge.MACHINE_SETTINGS.powerRequired()
                && generatorType() == AutoGeneratorType.LEGACY;
    }

    private boolean requestPower(ServerLevel serverLevel) {
        if (powerCorePos == null || powerCoreDimension.isBlank()
                || !powerCoreDimension.equals(serverLevel.dimension().location().toString())
                || !serverLevel.hasChunkAt(powerCorePos)) return false;
        if (!(serverLevel.getBlockEntity(powerCorePos) instanceof PowerCoreBlockEntity core)) {
            powerCorePos = null;
            powerCoreDimension = "";
            setChanged();
            return false;
        }
        if (!core.addGenerator(serverLevel, worldPosition)) return false;
        return core.supplyPower(serverLevel, NexGensNeoForge.MACHINE_SETTINGS.powerPerCycle());
    }

    private boolean overheatingEnabled() {
        NexGensMachineSettings settings = NexGensNeoForge.MACHINE_SETTINGS;
        return isNetheriteVariant() ? settings.overheatNetherite() : settings.overheatLegacy();
    }

    private void coolHeat() {
        if (heat > 0.0) {
            heat = Math.max(0.0, heat - NexGensNeoForge.MACHINE_SETTINGS.idleCoolingPerTick());
            setChanged();
        }
    }

    public boolean isNetheriteVariant() {
        return getBlockState().getBlock() instanceof AutoGenBlock block && block.isNetheriteVariant();
    }

    public boolean isBroken() { return !isNetheriteVariant() && durability <= 0; }
    public int durability() { return isNetheriteVariant() ? -1 : durability; }
    public double heat() { return heat; }
    public int overheatTicksRemaining() { return overheatTicksRemaining; }
    public int maxDurability() { return NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability(); }
    public boolean repairToFull() {
        if (isNetheriteVariant() || durability >= maxDurability()) return false;
        durability = maxDurability();
        heat = 0.0;
        overheatTicksRemaining = 0;
        noPower = false;
        setChanged();
        return true;
    }

    public boolean linkToPowerCore(ServerLevel serverLevel, BlockPos corePos, String dimension,
                                   PowerCoreBlockEntity core) {
        if (generatorType() != AutoGeneratorType.LEGACY) return false;
        if (!serverLevel.dimension().location().toString().equals(dimension)
                || !serverLevel.hasChunkAt(corePos)
                || worldPosition.distSqr(corePos) > Math.pow(NexGensNeoForge.MACHINE_SETTINGS.maxLinkDistance(), 2)) return false;
        if (core == null) return false;
        if (isLinkedTo(corePos, dimension)) return core.addGenerator(serverLevel, worldPosition);
        if (!core.addGenerator(serverLevel, worldPosition)) return false;
        // Add the new link first. Removing the old link afterwards keeps this generator
        // connected even when the old and new cores are the same position.
        BlockPos previousPos = powerCorePos;
        String previousDimension = powerCoreDimension;
        powerCorePos = corePos.immutable();
        powerCoreDimension = dimension;
        if (previousPos != null && !previousPos.equals(corePos)
                && previousDimension.equals(serverLevel.dimension().location().toString())
                && serverLevel.hasChunkAt(previousPos)
                && serverLevel.getBlockEntity(previousPos) instanceof PowerCoreBlockEntity oldCore) {
            oldCore.removeGenerator(worldPosition);
        }
        noPower = false;
        setChanged();
        return true;
    }

    public void unlinkPowerCore(ServerLevel serverLevel) {
        if (powerCorePos != null && powerCoreDimension.equals(serverLevel.dimension().location().toString())
                && serverLevel.hasChunkAt(powerCorePos)
                && serverLevel.getBlockEntity(powerCorePos) instanceof PowerCoreBlockEntity core) {
            core.removeGenerator(worldPosition);
        }
        powerCorePos = null;
        powerCoreDimension = "";
        noPower = true;
        setChanged();
    }

    /** Remove the reverse link when this block is mined, but retain the portable coordinates on its item. */
    public void detachPowerCoreBeforeBreak(ServerLevel serverLevel) {
        if (powerCorePos != null && powerCoreDimension.equals(serverLevel.dimension().location().toString())
                && serverLevel.hasChunkAt(powerCorePos)
                && serverLevel.getBlockEntity(powerCorePos) instanceof PowerCoreBlockEntity core) {
            core.removeGenerator(worldPosition);
        }
        setChanged();
    }

    public void clearPowerLinkFromCore() {
        powerCorePos = null;
        powerCoreDimension = "";
        noPower = true;
        setChanged();
    }

    public boolean isLinkedTo(BlockPos corePos, String dimension) {
        return powerCorePos != null && powerCorePos.equals(corePos)
                && powerCoreDimension.equals(dimension);
    }

    public BlockPos powerCorePos() { return powerCorePos; }
    public String powerCoreDimension() { return powerCoreDimension; }
    public boolean noPower() { return noPower; }


    private int productionIntervalTicks(AutoGeneratorSettings config) {
        AutoGeneratorType type = generatorType();
        return type.isSpecialized() ? type.productionIntervalTicks() : config.intervalTicks();
    }

    private double productionIntervalSeconds() {
        return productionIntervalTicks(NexGensNeoForge.AUTO_SETTINGS) / 20.0D;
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
            var id = NexGensIds.tryParse(selected.get().blockId());
            if (id != null && BuiltInRegistries.BLOCK.getOptional(id).isPresent()) {
                if (kind == GeneratorKind.OVERWORLD && fluid.useDeepslateVariants() && worldPosition.getY() < 0) {
                    var deep = NexGensIds.fromNamespaceAndPath(id.getNamespace(), "deepslate_" + id.getPath());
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
        var id = NexGensIds.tryParse(selected.itemId());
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
                var itemId = NexGensIds.tryParse(drop.itemId());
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
        IItemHandler handler = NexGensItemCapabilities.getItemHandler(
                level, below, net.minecraft.core.Direction.UP);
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

    /** Applies portable data after the version adapter has decoded the platform NBT format. */
    public void applyPortableData(String modeValue, String ownerIdValue, String ownerNameValue,
                                  int durabilityValue, double heatValue, int overheatValue,
                                  String powerCorePosValue, String powerCoreDimensionValue) {
        if (!canMutateInventory()) return;
        try {
            mode = Mode.valueOf(modeValue == null ? "COBBLE" : modeValue);
        } catch (IllegalArgumentException ignored) {
            mode = Mode.COBBLE;
        }
        try {
            ownerId = ownerIdValue == null || ownerIdValue.isBlank() ? null : UUID.fromString(ownerIdValue);
        } catch (IllegalArgumentException ignored) {
            ownerId = null;
        }
        ownerName = ownerNameValue == null || ownerNameValue.isBlank() ? "Unknown" : ownerNameValue;
        durability = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability(), durabilityValue));
        heat = Double.isFinite(heatValue) ? Math.max(0.0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxHeat(), heatValue)) : 0.0;
        overheatTicksRemaining = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.overheatTicks(), overheatValue));
        try { powerCorePos = powerCorePosValue == null || powerCorePosValue.isBlank() ? null : BlockPos.of(Long.parseLong(powerCorePosValue)); }
        catch (NumberFormatException ignored) { powerCorePos = null; }
        powerCoreDimension = powerCorePos == null || powerCoreDimensionValue == null ? "" : powerCoreDimensionValue;
        if (isNetheriteVariant()) { durability = NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability(); }
        setChanged();
    }

    public void setOwner(Player player) {
        if (!canMutateInventory()) return;
        ownerId = player.getUUID();
        ownerName = player.getName().getString();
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
    public String status() {
        if (isBroken()) return "Broken";
        if (noPower && requiresPower()) return "No Power";
        if (overheatTicksRemaining > 0) return "Overheated";
        if (storageFull) return "Storage Full";
        if (!NexGensNeoForge.AUTO_SETTINGS.enabled()) return "Disabled";
        return "Running";
    }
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
        return NexGensPermissions.isOperator(player) || (ownerId != null && ownerId.equals(player.getUUID()));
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
        private final AutoGenBlockEntityCore generator;
        private final Player viewer;
        DashboardContainer(AutoGenBlockEntityCore generator, Player viewer) { this.generator = generator; this.viewer = viewer; }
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
                case 26 -> named(Items.CLOCK, String.format(java.util.Locale.ROOT, "Production: %.0f seconds", generator.intervalSeconds()), ChatFormatting.YELLOW,
                        "One output cycle every " + String.format(java.util.Locale.ROOT, "%.0f seconds", generator.intervalSeconds()));
                case 29 -> named(Items.IRON_INGOT,
                        generator.isNetheriteVariant() ? "Durability: Infinite" : "Durability: " + generator.durability() + " / " + generator.maxDurability(),
                        ChatFormatting.YELLOW, "Each successful production cycle uses one durability.");
                case 30 -> named(Items.BLAZE_POWDER,
                        String.format(java.util.Locale.ROOT, "Heat: %.1f / %.1f", generator.heat(), NexGensNeoForge.MACHINE_SETTINGS.maxHeat()),
                        ChatFormatting.GOLD, heatPercentText(generator), "Idle generators cool down automatically.");
                case 32, 33, 34, 35, 36 -> heatBarPiece(generator, slot - 32);
                case 31 -> statusIcon(generator.status());
                case 47 -> generator.generatorType().isSpecialized()
                        ? named(BuiltInRegistries.BLOCK.getOptional(NexGensIds.tryParse(generator.generatorType().coreBlockId()))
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

        private String heatPercentText(AutoGenBlockEntityCore generator) {
            double max = NexGensNeoForge.MACHINE_SETTINGS.maxHeat();
            int percent = max <= 0 ? 0 : (int) Math.round(Math.min(1.0, generator.heat() / max) * 100.0);
            return "Heat level: " + percent + "%";
        }

        private ItemStack heatBarPiece(AutoGenBlockEntityCore generator, int segment) {
            double max = NexGensNeoForge.MACHINE_SETTINGS.maxHeat();
            double ratio = max <= 0 ? 0 : Math.min(1.0, generator.heat() / max);
            int filled = (int) Math.ceil(ratio * 5.0);
            boolean active = segment < filled;
            Item item = active ? (ratio >= 0.8 ? Items.RED_STAINED_GLASS_PANE : Items.ORANGE_STAINED_GLASS_PANE)
                    : Items.GRAY_STAINED_GLASS_PANE;
            return named(item, "Heat " + (segment + 1) + "/5", active ? ChatFormatting.GOLD : ChatFormatting.GRAY,
                    heatPercentText(generator));
        }

        private ItemStack statusIcon(String status) {
            return switch (status) {
                case "Broken" -> named(Items.CRACKED_STONE_BRICKS, "Status: Broken", ChatFormatting.RED,
                        "Repair this generator to restore production.");
                case "No Power" -> named(Items.REDSTONE_BLOCK, "Status: No Power", ChatFormatting.RED,
                        "Link this generator to a Power Core with the Power Linker.");
                case "Overheated" -> named(Items.MAGMA_BLOCK, "Status: Overheated", ChatFormatting.GOLD,
                        "Cooldown remaining: " + String.format(java.util.Locale.ROOT, "%.1f seconds", generator.overheatTicksRemaining() / 20.0),
                        "Production resumes when the cooling period ends.");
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
        private final AutoGenBlockEntityCore generator;
        private final Player viewer;
        StorageViewContainer(AutoGenBlockEntityCore generator, Player viewer) { this.generator = generator; this.viewer = viewer; }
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

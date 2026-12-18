package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.NexGensMachineSettings;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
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
    protected double heat;
    /** Ice placed in the coolant slot; consumed to cool a hot generator. */
    protected ItemStack coolant = ItemStack.EMPTY;
    public static final double ICE_USE_THRESHOLD = 0.5; // an Ice is used once heat reaches this share of max
    public static final double ICE_COOLING = 0.5;       // and removes this share of max heat
    protected int overheatTicksRemaining;
    private boolean storageFull;
    protected AutoGenBlockEntityCore(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected final void tickServer(ServerLevel serverLevel) {
        tickMachine(serverLevel);
        updateLightAndSound(serverLevel);
    }

    /** Lit state drives the block light; sounds are audible machine feedback. */
    private void updateLightAndSound(ServerLevel level) {
        int status = statusCode();
        boolean running = status == 0;
        BlockState state = getBlockState();
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) != running) {
            level.setBlock(worldPosition, state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, running), 3);
        }
        long phase = Math.floorMod(level.getGameTime() + worldPosition.asLong(), 60L);
        if (running && phase == 0L) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.22F, 1.6F);
        }
        if (overheatTicksRemaining > 0 && phase % 20L == 0L) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.FIRE_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 1.0F);
        }
    }

    private void tickMachine(ServerLevel serverLevel) {
        AutoGeneratorSettings config = NexGensNeoForge.AUTO_SETTINGS;
        if (!config.enabled()) {
            coolHeat();
            return;
        }
        if (overheatTicksRemaining == 0) useCoolant(serverLevel);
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

        generatePending(serverLevel, config);
        if (overheatingEnabled()) {
            heat = Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxHeat(),
                    heat + NexGensNeoForge.MACHINE_SETTINGS.heatPerCycle());
            if (heat >= NexGensNeoForge.MACHINE_SETTINGS.maxHeat()) {
                overheatTicksRemaining = NexGensNeoForge.MACHINE_SETTINGS.overheatTicks();
                heat = 0.0;
                serverLevel.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.GENERIC_BURN, net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 0.9F);
            }
        }
        setChanged();
        processPending(serverLevel);
    }

    boolean overheatingEnabled() {
        return generatorType() == AutoGeneratorType.NETHERITE
                ? NexGensNeoForge.MACHINE_SETTINGS.overheatNetherite()
                : NexGensNeoForge.MACHINE_SETTINGS.overheatLegacy();
    }

    private void useCoolant(ServerLevel level) {
        if (coolant.isEmpty() || !coolant.is(Items.ICE) || !overheatingEnabled()) return;
        double max = NexGensNeoForge.MACHINE_SETTINGS.maxHeat();
        if (max <= 0.0 || heat < max * ICE_USE_THRESHOLD) return;
        coolant.shrink(1);
        if (coolant.isEmpty()) coolant = ItemStack.EMPTY;
        heat = Math.max(0.0, heat - max * ICE_COOLING);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE,
                worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5,
                10, 0.22, 0.12, 0.22, 0.01);
        setChanged();
    }

    public ItemStack coolant() { return coolant; }
    public Container coolantView() { return new CoolantContainer(this); }

    /** One-slot view of the coolant for the machine menu. */
    private static final class CoolantContainer implements Container {
        private final AutoGenBlockEntityCore owner;
        CoolantContainer(AutoGenBlockEntityCore owner) { this.owner = owner; }
        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return owner.coolant.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? owner.coolant : ItemStack.EMPTY; }
        @Override public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || amount <= 0 || owner.coolant.isEmpty()) return ItemStack.EMPTY;
            ItemStack out = owner.coolant.split(amount);
            if (owner.coolant.isEmpty()) owner.coolant = ItemStack.EMPTY;
            owner.setChanged();
            return out;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack out = owner.coolant;
            owner.coolant = ItemStack.EMPTY;
            return out;
        }
        @Override public void setItem(int slot, ItemStack stack) {
            if (slot != 0) return;
            owner.coolant = stack.isEmpty() ? ItemStack.EMPTY : stack;
            owner.setChanged();
        }
        @Override public void setChanged() { owner.setChanged(); }
        @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(owner, player); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.is(Items.ICE); }
        @Override public void clearContent() { owner.coolant = ItemStack.EMPTY; }
    }

    private void coolHeat() {
        if (heat > 0.0) {
            heat = Math.max(0.0, heat - NexGensNeoForge.MACHINE_SETTINGS.idleCoolingPerTick());
            setChanged();
        }
    }


    /** Current stored heat used by the generator dashboard and portable item state. */
    public double heat() { return heat; }

    /** Remaining overheat cooldown in server ticks. */
    public int overheatTicksRemaining() { return overheatTicksRemaining; }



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
        if (!coolant.isEmpty()) {
            Block.popResource(targetLevel, worldPosition, coolant.copy());
            coolant = ItemStack.EMPTY;
        }
        setChanged();
    }

    private boolean isPendingEmpty() { return pending.isEmpty(); }

    /** Applies portable data after the version adapter has decoded the platform NBT format. */
    public void applyPortableData(String modeValue, String ownerIdValue, String ownerNameValue,
                                  double heatValue, int overheatValue) {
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
        syncToClients();
        ownerName = ownerNameValue == null || ownerNameValue.isBlank() ? "Unknown" : ownerNameValue;
        heat = Double.isFinite(heatValue) ? Math.max(0.0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxHeat(), heatValue)) : 0.0;
        overheatTicksRemaining = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.overheatTicks(), overheatValue));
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
    /** The client needs the mode to show the right hologram, so only that is sent. */
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Mode", mode.name());
        return tag;
    }

    private void syncToClients() {
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public void toggleMode() {
        if (!canMutateInventory() || generatorType().isSpecialized()) return;
        mode = mode == Mode.COBBLE ? Mode.NETHER : Mode.COBBLE;
        tickCounter = 0;
        setChanged();
        syncToClients();
    }
    /** 0 running, 1 overheated, 2 storage full, 3 disabled. */
    public int statusCode() {
        if (!NexGensNeoForge.AUTO_SETTINGS.enabled()) return 3;
        if (overheatTicksRemaining > 0) return 1;
        if (storageFull) return 2;
        return 0;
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

    /** Opens the single NexGens machine screen: status, controls and take-only storage. */
    public void openDashboard(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new GeneratorMenu(id, inventory, this),
                Component.literal(generatorType().displayName())));
    }

    /** Kept for API compatibility: storage lives inside the same screen now. */
    public void openStorage(Player player) { openDashboard(player); }

    /** Moves as much stored output as fits into the player's inventory. Nothing is ever deleted. */
    public void transferAllTo(Player player) {
        if (!canMutateInventory()) return;
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stored = items.get(slot);
            if (stored.isEmpty()) continue;
            ItemStack moving = stored.copy();
            int before = moving.getCount();
            player.getInventory().add(moving);
            int moved = before - moving.getCount();
            if (moved > 0) removeItem(slot, moved);
        }
    }

    /**
     * Custom machine menu. It is not a chest: slot positions, labels and the stat panel are
     * laid out by {@code GeneratorScreen}. Stats travel through ContainerData (16-bit values).
     */
    public static final class GeneratorMenu extends net.minecraft.world.inventory.AbstractContainerMenu {
        public static final int STORAGE_SLOTS = 27;
        public static final int WIDTH = 176;
        public static final int HEIGHT = 236;
        public static final int STORAGE_X = 8;
        public static final int STORAGE_Y = 84;
        public static final int INVENTORY_X = 8;
        public static final int INVENTORY_Y = 154;
        public static final int HOTBAR_Y = 212;
        public static final int COOLANT_X = 149;
        public static final int COOLANT_Y = 41;
        public static final int COOLANT_SLOT = STORAGE_SLOTS + 36;

        public static final int D_STATUS = 0;      // statusCode()
        public static final int D_HEAT_PERMILLE = 1;
        public static final int D_INTERVAL_TENTHS = 2;
        public static final int D_MODE = 3;        // 0 cobble, 1 nether
        public static final int D_CHANCE_TENTHS = 4;
        public static final int D_OWNER_LEVEL = 5;
        public static final int D_SPECIALIZED = 6; // 1 when the generator has a fixed output pool
        public static final int D_COOLDOWN_SECONDS = 7;
        public static final int D_OVERHEAT_ENABLED = 8;
        public static final int DATA_COUNT = 9;

        public static final int BUTTON_TOGGLE_MODE = 0;
        public static final int BUTTON_TAKE_ALL = 1;

        private final AutoGenBlockEntityCore generator;
        private final net.minecraft.world.inventory.ContainerData data;

        /** Client constructor. */
        public GeneratorMenu(int id, Inventory inventory) {
            this(id, inventory, null);
        }

        /** Server constructor; {@code generator} is null on the client. */
        public GeneratorMenu(int id, Inventory inventory, AutoGenBlockEntityCore generator) {
            super(NexGensNeoForge.GENERATOR_MENU_TYPE.get(), id);
            this.generator = generator;
            Container storage = generator != null ? generator : new net.minecraft.world.SimpleContainer(STORAGE_SLOTS);
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new OutputSlot(storage, col + row * 9, STORAGE_X + col * 18, STORAGE_Y + row * 18));
                }
            }
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
            }
            Container coolantContainer = generator != null ? generator.coolantView()
                    : new net.minecraft.world.SimpleContainer(1);
            addSlot(new CoolantSlot(coolantContainer, 0, COOLANT_X, COOLANT_Y));
            this.data = generator != null ? serverData(generator)
                    : new net.minecraft.world.inventory.SimpleContainerData(DATA_COUNT);
            addDataSlots(this.data);
        }

        private static net.minecraft.world.inventory.ContainerData serverData(AutoGenBlockEntityCore g) {
            return new net.minecraft.world.inventory.ContainerData() {
                @Override public int get(int index) {
                    return switch (index) {
                        case D_STATUS -> g.statusCode();
                        case D_HEAT_PERMILLE -> {
                            double max = NexGensNeoForge.MACHINE_SETTINGS.maxHeat();
                            yield max <= 0 ? 0 : (int) Math.round(Math.min(1.0, g.heat() / max) * 1000.0);
                        }
                        case D_INTERVAL_TENTHS -> (int) Math.min(32767, Math.round(g.intervalSeconds() * 10.0));
                        case D_MODE -> g.mode == Mode.COBBLE ? 0 : 1;
                        case D_CHANCE_TENTHS -> (int) Math.min(32767, Math.round(g.chanceForDisplay() * 10.0));
                        case D_OWNER_LEVEL -> Math.min(32767, g.ownerLevelForDisplay());
                        case D_SPECIALIZED -> g.generatorType().isSpecialized() ? 1 : 0;
                        case D_COOLDOWN_SECONDS -> (int) Math.min(32767, g.overheatTicksRemaining() / 20);
                        case D_OVERHEAT_ENABLED -> g.overheatingEnabled() ? 1 : 0;
                        default -> 0;
                    };
                }
                @Override public void set(int index, int value) { }
                @Override public int getCount() { return DATA_COUNT; }
            };
        }

        public int data(int index) { return data.get(index); }

        @Override
        public boolean clickMenuButton(Player player, int id) {
            if (generator == null || generator.isRemoved() || !generator.canAccess(player)) return false;
            if (id == BUTTON_TOGGLE_MODE) { generator.toggleMode(); return true; }
            if (id == BUTTON_TAKE_ALL) { generator.transferAllTo(player); return true; }
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
            Slot slot = this.slots.get(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index < STORAGE_SLOTS || index == COOLANT_SLOT) {
                // Output and coolant go back to the player's inventory.
                if (!moveItemStackTo(stack, STORAGE_SLOTS, STORAGE_SLOTS + 36, true)) return ItemStack.EMPTY;
            } else if (stack.is(Items.ICE)) {
                if (!moveItemStackTo(stack, COOLANT_SLOT, COOLANT_SLOT + 1, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
            return original;
        }

        @Override
        public boolean stillValid(Player player) {
            return generator == null
                    || (!generator.isRemoved() && generator.canAccess(player)
                    && Container.stillValidBlockEntity(generator, player));
        }

        /** Accepts plain Ice only (not packed or blue ice). */
        private static final class CoolantSlot extends Slot {
            CoolantSlot(Container container, int index, int x, int y) { super(container, index, x, y); }
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Items.ICE); }
        }

        /** Output slots never accept items. */
        private static final class OutputSlot extends Slot {
            OutputSlot(Container container, int index, int x, int y) { super(container, index, x, y); }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        }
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

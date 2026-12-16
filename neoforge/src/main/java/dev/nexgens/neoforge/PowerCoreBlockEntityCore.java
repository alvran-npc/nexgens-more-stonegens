package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashSet;
import java.util.Set;

/** Shared demand-driven Power Core. It consumes fuel only when a linked generator requests energy. */
public abstract class PowerCoreBlockEntityCore extends BlockEntity implements WorldlyContainer {
    protected final NonNullList<ItemStack> fuelInventory = NonNullList.withSize(1, ItemStack.EMPTY);
    protected final Set<Long> linkedGenerators = new LinkedHashSet<>();
    protected int powerBuffer;
    protected java.util.UUID ownerId;
    protected String ownerName = "Unknown";

    protected PowerCoreBlockEntityCore(BlockPos pos, BlockState state) {
        super(NexGensNeoForge.POWER_CORE_BE_TYPE.get(), pos, state);
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return fuelInventory.getFirst().isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? fuelInventory.getFirst() : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || amount <= 0) return ItemStack.EMPTY;
        ItemStack result = net.minecraft.world.ContainerHelper.removeItem(fuelInventory, slot, amount);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack result = fuelInventory.set(0, ItemStack.EMPTY);
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot != 0 || stack == null || (!stack.isEmpty() && !canAcceptFuel(stack))) return;
        fuelInventory.set(0, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(Math.min(stack.getCount(), getMaxStackSize(stack))));
        setChanged();
    }
    @Override public void setChanged() { super.setChanged(); }
    @Override public boolean stillValid(Player player) { return !isRemoved() && canAccess(player) && Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { fuelInventory.set(0, ItemStack.EMPTY); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && canAcceptFuel(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[] { 0 }; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    public boolean canAccess(Player player) {
        return NexGensNeoForge.AUTO_SETTINGS.accessMode() == AutoGeneratorSettings.AccessMode.EVERYONE
                || NexGensPermissions.isOperator(player)
                || (ownerId != null && ownerId.equals(player.getUUID()));
    }

    public void setOwner(Player player) {
        ownerId = player.getUUID(); ownerName = player.getName().getString(); setChanged();
    }
    public java.util.UUID ownerId() { return ownerId; }
    public String ownerName() { return ownerName; }
    public int powerBuffer() { return powerBuffer; }
    public ItemStack fuelStack() { return fuelInventory.getFirst(); }

    /** Drop the remaining fuel exactly once when the Power Core is broken. */
    public void spillFuel(ServerLevel serverLevel) {
        if (!serverLevel.getServer().isSameThread()) return;
        ItemStack fuel = fuelInventory.set(0, ItemStack.EMPTY);
        if (!fuel.isEmpty()) Block.popResource(serverLevel, worldPosition, fuel);
        setChanged();
    }

    public boolean canAcceptFuel(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.COAL)
                || level == null || !(level instanceof ServerLevel serverLevel)) return false;
        return NexGensFuel.burnTime(stack, serverLevel) > 0;
    }

    /** Returns false without consuming power when the stored buffer cannot satisfy the whole request. */
    public boolean supplyPower(ServerLevel serverLevel, int demand) {
        if (demand <= 0 || level != serverLevel || !serverLevel.getServer().isSameThread()) return false;
        while (powerBuffer < demand) {
            ItemStack fuel = fuelInventory.getFirst();
            if (fuel.isEmpty()) break;
            int burnTicks = NexGensFuel.burnTime(fuel, serverLevel);
            if (burnTicks <= 0) break;

            ItemStack consumed = fuel.copyWithCount(1);
            fuel.shrink(1);
            ItemStack remainder = NexGensFuel.remainder(consumed);
            if (!remainder.isEmpty()) {
                if (fuel.isEmpty()) fuelInventory.set(0, remainder);
                else Block.popResource(serverLevel, worldPosition, remainder);
            }
            long generated = (long) burnTicks * NexGensNeoForge.MACHINE_SETTINGS.powerMultiplier();
            powerBuffer = (int) Math.min(Integer.MAX_VALUE, (long) powerBuffer + generated);
        }
        if (powerBuffer < demand) {
            updateLitState();
            setChanged();
            return false;
        }
        powerBuffer -= demand;
        updateLitState();
        setChanged();
        return true;
    }

    private void updateLitState() {
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        if (state.hasProperty(PowerCoreBlock.LIT) && state.getValue(PowerCoreBlock.LIT) != (powerBuffer > 0)) {
            level.setBlock(worldPosition, state.setValue(PowerCoreBlock.LIT, powerBuffer > 0), Block.UPDATE_CLIENTS);
        }
    }

    public boolean addGenerator(ServerLevel serverLevel, BlockPos generatorPos) {
        pruneLinks(serverLevel);
        long key = generatorPos.asLong();
        if (linkedGenerators.contains(key)) return true;
        if (linkedGenerators.size() >= NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorsPerCore()) return false;
        linkedGenerators.add(key);
        setChanged();
        return true;
    }

    public void removeGenerator(BlockPos generatorPos) {
        if (linkedGenerators.remove(generatorPos.asLong())) setChanged();
    }

    public int linkedCount(ServerLevel level) {
        pruneLinks(level);
        return linkedGenerators.size();
    }

    /** True only when both the Core reverse index and the generator endpoint agree. */
    public boolean isGeneratorLinked(ServerLevel level, BlockPos generatorPos) {
        if (!level.hasChunkAt(generatorPos) || !linkedGenerators.contains(generatorPos.asLong())) return false;
        return level.getBlockEntity(generatorPos) instanceof AutoGenBlockEntity generator
                && generator.isLinkedTo(worldPosition, NexGensLevel.dimensionId(level));
    }

    private void pruneLinks(ServerLevel serverLevel) {
        linkedGenerators.removeIf(key -> {
            BlockPos pos = BlockPos.of(key);
            if (!serverLevel.hasChunkAt(pos)) return false; // Never force-load or discard an unloaded link.
            return !(serverLevel.getBlockEntity(pos) instanceof AutoGenBlockEntity generator)
                    || !generator.isLinkedTo(worldPosition, NexGensLevel.dimensionId(serverLevel));
        });
    }

    public void unlinkAllLoadedGenerators(ServerLevel serverLevel) {
        for (long key : Set.copyOf(linkedGenerators)) {
            BlockPos pos = BlockPos.of(key);
            if (serverLevel.hasChunkAt(pos)
                    && serverLevel.getBlockEntity(pos) instanceof AutoGenBlockEntity generator) {
                generator.clearPowerLinkFromCore();
            }
        }
        linkedGenerators.clear();
        setChanged();
    }

    public void openDashboard(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new PowerCoreMenu(id, inventory, new PowerCoreMenuContainer(this, viewer)),
                Component.literal("Power Core")));
    }

    public static PowerCoreMenu createClientMenu(int id, Inventory inventory) {
        return new PowerCoreMenu(id, inventory, new net.minecraft.world.SimpleContainer(9));
    }

    public static final class PowerCoreMenu extends ChestMenu {
        public PowerCoreMenu(int id, Inventory inventory, Container container) {
            super(NexGensNeoForge.POWER_CORE_MENU_TYPE.get(), id, inventory, container, 1);
        }
        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return false; }
    }

    private static final class PowerCoreMenuContainer implements Container {
        private final PowerCoreBlockEntityCore core;
        private final Player viewer;
        PowerCoreMenuContainer(PowerCoreBlockEntityCore core, Player viewer) { this.core=core; this.viewer=viewer; }
        @Override public int getContainerSize() { return 9; }
        @Override public boolean isEmpty() { return core.fuelStack().isEmpty(); }
        @Override public ItemStack getItem(int slot) {
            return switch (slot) {
                case 0 -> core.fuelStack();
                case 4 -> named(NexGensNeoForge.POWER_CORE_ITEM.get(), "Stored power: " + core.powerBuffer(), "Power is consumed only when a linked generator requests it.");
                case 7 -> named(core.powerBuffer() > 0 ? Items.LIME_DYE : Items.COAL, core.powerBuffer() > 0 ? "Status: Powered" : "Status: Waiting for coal or demand",
                        core.powerBuffer() > 0 ? "The buffer contains usable power." : "Coal is consumed only when a linked generator requests power.");
                case 8 -> named(NexGensNeoForge.POWER_LINKER_ITEM.get(), "Linked generators: " + (core.level instanceof ServerLevel s ? core.linkedCount(s) : core.linkedGenerators.size()), "Maximum: " + NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorsPerCore());
                default -> ItemStack.EMPTY;
            };
        }
        private static ItemStack named(net.minecraft.world.item.Item item, String name, String lore) {
            ItemStack stack = new ItemStack(item);
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    Component.literal(name).withStyle(s -> s.withItalic(false).withBold(false)));
            stack.set(net.minecraft.core.component.DataComponents.LORE,
                    new net.minecraft.world.item.component.ItemLore(java.util.List.of(Component.literal(lore).withStyle(s -> s.withItalic(false).withBold(false)))));
            return stack;
        }
        @Override public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || amount <= 0 || core.fuelStack().isEmpty()) return ItemStack.EMPTY;
            ItemStack fuel = core.fuelStack();
            ItemStack out = fuel.split(amount);
            core.setChanged();
            return out;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) { return slot == 0 ? removeItem(0, core.fuelStack().getCount()) : ItemStack.EMPTY; }
        @Override public void setItem(int slot, ItemStack stack) {
            if (slot == 0 && (stack.isEmpty() || core.canAcceptFuel(stack))) {
                core.fuelInventory.set(0, stack);
                core.setChanged();
            }
        }
        @Override public void setChanged() { core.setChanged(); }
        @Override public boolean stillValid(Player player) { return !core.isRemoved() && core.canAccess(player) && Container.stillValidBlockEntity(core, player); }
        @Override public void clearContent() { core.fuelInventory.set(0, ItemStack.EMPTY); core.setChanged(); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && core.canAcceptFuel(stack); }
        @Override public boolean canTakeItem(Container target, int slot, ItemStack stack) { return slot == 0; }
    }
}

package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.NexGensMachineSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceKey;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Server-side virtual-kill engine. Probe entities are never added to the world. */
public abstract class SmartSpawnerBlockEntityCore extends BlockEntity implements WorldlyContainer {
    private static final int MAX_STORAGE_PAGES = 32;
    private static final int SLOTS_PER_PAGE = 45;
    protected final NonNullList<ItemStack> storage = NonNullList.withSize(MAX_STORAGE_PAGES * SLOTS_PER_PAGE, ItemStack.EMPTY);
    protected final List<ItemStack> pending = new ArrayList<>();
    protected final Set<String> allowedItemIds = new HashSet<>();
    protected String mobId = "minecraft:pig";
    protected int stackCount = 1;
    protected int storedExperience;
    protected int tickCounter;
    protected UUID ownerId;
    protected String ownerName = "Unknown";
    protected boolean filterMode;
    private final int[] exposedSlots = java.util.stream.IntStream.range(0, storage.size()).toArray();
    private boolean warnedMissingLoot;

    protected SmartSpawnerBlockEntityCore(BlockPos pos, BlockState state) {
        super(NexGensNeoForge.SMART_SPAWNER_BE_TYPE.get(), pos, state);
    }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                                  SmartSpawnerBlockEntityCore entity) {
        if (level instanceof ServerLevel serverLevel && !level.isClientSide()) entity.tickServer(serverLevel);
    }

    private void tickServer(ServerLevel level) {
        if (!level.getServer().isSameThread()) return;
        processPending();
        NexGensMachineSettings settings = NexGensNeoForge.MACHINE_SETTINGS;
        if (++tickCounter < settings.smartSpawnerCycleTicks()) return;
        tickCounter = 0;
        produceVirtualKills(level, settings, pending.isEmpty());
        setChanged();
    }

    private void produceVirtualKills(ServerLevel level, NexGensMachineSettings settings, boolean produceLoot) {
        if (settings.smartSpawnerMobBlacklist().contains(mobId)) return;
        NexGensSmartSpawnerLoot.MobData cachedMob = NexGensSmartSpawnerLoot.resolve(mobId);
        EntityType<?> type = cachedMob == null ? null : cachedMob.entityType();
        if (type == null) {
            if (!warnedMissingLoot) {
                NexGensNeoForge.LOGGER.warning("Smart Spawner has unknown mob type '" + mobId + "'; production is paused.");
                warnedMissingLoot = true;
            }
            return;
        }
        ResourceKey<LootTable> lootKey = cachedMob.lootTable();
        if (lootKey == null) {
            if (!warnedMissingLoot) {
                NexGensNeoForge.LOGGER.warning("Smart Spawner mob '" + mobId + "' has no loot table; production is paused.");
                warnedMissingLoot = true;
            }
            return;
        }
        Entity probe = NexGensSmartSpawnerLoot.createProbe(type, level);
        if (probe == null) {
            if (!warnedMissingLoot) {
                NexGensNeoForge.LOGGER.warning("Smart Spawner could not create a non-spawned loot probe for '" + mobId + "'.");
                warnedMissingLoot = true;
            }
            return;
        }
        warnedMissingLoot = false;
        probe.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);

        int min = settings.smartSpawnerMinKills();
        int max = settings.smartSpawnerMaxKills();
        long kills = (long) (min + level.random.nextInt(max - min + 1)) * stackCount;
        ServerPlayer player = settings.smartSpawnerSimulatePlayerKill() ? resolveKillPlayer(level) : null;
        int experiencePerKill = probe instanceof LivingEntity living ? Math.max(0, living.getExperienceReward(level, player)) : 0;
        storedExperience = (int) Math.min(settings.smartSpawnerMaxExperience(),
                Math.min(Integer.MAX_VALUE, (long) storedExperience + (long) experiencePerKill * kills));

        if (!produceLoot || isStorageFull()) {
            setChanged();
            return;
        }

        LootTable table = level.getServer().reloadableRegistries().getLootTable(lootKey);
        int rolls = (int) Math.min(kills, settings.smartSpawnerMaxLootRolls());
        long baseScale = kills / rolls;
        int remainder = (int) (kills % rolls);
        ItemStack lootingTool = createLootingTool(level, settings.smartSpawnerLootingLevel());
        for (int roll = 0; roll < rolls; roll++) {
            LootParams.Builder builder = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                    .withParameter(LootContextParams.THIS_ENTITY, probe)
                    .withParameter(LootContextParams.DAMAGE_SOURCE, player == null
                            ? level.damageSources().generic() : level.damageSources().playerAttack(player))
                    .withParameter(LootContextParams.TOOL, lootingTool)
                    .withLuck(player == null ? 0.0F : player.getLuck());
            if (player != null) {
                builder.withParameter(LootContextParams.ATTACKING_ENTITY, player)
                        .withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                        .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player);
            }
            List<ItemStack> drops;
            try {
                drops = table.getRandomItems(builder.create(LootContextParamSets.ENTITY));
            } catch (RuntimeException invalidLootTable) {
                NexGensNeoForge.LOGGER.warning("Smart Spawner could not roll loot table for " + mobId + ": " + invalidLootTable.getMessage());
                return;
            }
            long scale = baseScale + (level.random.nextInt(rolls) < remainder ? 1L : 0L);
            if (scale <= 0) continue;
            for (ItemStack drop : drops) addScaledDrop(drop, scale);
        }
        processPending();
        setChanged();
    }

    private ServerPlayer resolveKillPlayer(ServerLevel level) {
        if (ownerId != null) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null && owner.level() == level) return owner;
        }
        ServerPlayer nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ServerPlayer candidate : level.getServer().getPlayerList().getPlayers()) {
            if (candidate.level() != level) continue;
            double distance = candidate.distanceToSqr(Vec3.atCenterOf(worldPosition));
            if (distance < nearestDistance) { nearest = candidate; nearestDistance = distance; }
        }
        if (nearest != null) return nearest;
        // A server-side fake player keeps player-only loot conditions working even when
        // no real player is online. This entity is used only in loot context and never spawned.
        return settingsSimulatePlayerFallback(level);
    }

    private static ServerPlayer settingsSimulatePlayerFallback(ServerLevel level) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
    }

    private static ItemStack createLootingTool(ServerLevel level, int looting) {
        ItemStack tool = new ItemStack(Items.DIAMOND_SWORD);
        if (looting > 0) {
            try {
                var enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOOTING);
                tool.enchant(enchantment, looting);
            } catch (RuntimeException ignored) {
                // The loot roll remains valid when a non-standard registry omits Looting.
            }
        }
        return tool;
    }

    private void addScaledDrop(ItemStack drop, long scale) {
        if (drop.isEmpty()) return;
        String itemId = BuiltInRegistries.ITEM.getKey(drop.getItem()).toString();
        if (filterMode && !allowedItemIds.contains(itemId)) return;
        long total = (long) drop.getCount() * scale;
        int maxStack = Math.max(1, drop.getMaxStackSize());
        while (total > 0) {
            int amount = (int) Math.min(total, maxStack);
            pending.add(drop.copyWithCount(amount));
            total -= amount;
        }
    }

    private void processPending() {
        if (pending.isEmpty()) return;
        int index = 0;
        while (index < pending.size()) {
            ItemStack remaining = pending.get(index);
            insertIntoStorage(remaining);
            if (remaining.isEmpty()) pending.remove(index);
            else index++;
        }
        setChanged();
    }

    private void insertIntoStorage(ItemStack incoming) {
        if (incoming.isEmpty()) return;
        int activeSlots = storageCapacity();
        for (int slot = 0; slot < activeSlots; slot++) {
            ItemStack existing = storage.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, incoming)) {
                int moved = Math.min(incoming.getCount(), existing.getMaxStackSize() - existing.getCount());
                if (moved > 0) { existing.grow(moved); incoming.shrink(moved); }
                if (incoming.isEmpty()) return;
            }
        }
        for (int slot = 0; slot < activeSlots; slot++) {
            if (storage.get(slot).isEmpty()) {
                int moved = Math.min(incoming.getCount(), incoming.getMaxStackSize());
                storage.set(slot, incoming.copyWithCount(moved));
                incoming.shrink(moved);
                if (incoming.isEmpty()) return;
            }
        }
    }

    public boolean isStorageFull() {
        if (!pending.isEmpty()) return true;
        for (int slot = 0; slot < storageCapacity(); slot++) {
            ItemStack stack = storage.get(slot);
            if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) return false;
        }
        return true;
    }

    public boolean canAccess(Player player) {
        return NexGensNeoForge.AUTO_SETTINGS.accessMode() == AutoGeneratorSettings.AccessMode.EVERYONE
                || NexGensPermissions.isOperator(player)
                || (ownerId != null && ownerId.equals(player.getUUID()));
    }

    public void setOwner(Player player) {
        ownerId = player.getUUID(); ownerName = player.getName().getString(); setChanged();
    }
    public UUID ownerId() { return ownerId; }
    public String ownerName() { return ownerName; }
    public String mobId() { return mobId; }
    public int stackCount() { return stackCount; }
    public int storedExperience() { return storedExperience; }
    public int storageUsed() { return (int) storage.subList(0, storageCapacity()).stream().filter(s -> !s.isEmpty()).count(); }
    public int storageCapacity() { return NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerStoragePages() * SLOTS_PER_PAGE; }
    public boolean filterMode() { return filterMode; }
    public Set<String> allowedItemIds() { return Set.copyOf(allowedItemIds); }

    public void setMobId(String id) {
        String canonicalId = NexGensIds.canonicalEntityTypeId(id);
        if (canonicalId == null) {
            NexGensNeoForge.LOGGER.warning("Invalid Smart Spawner mob ID '" + id + "'; using minecraft:pig.");
            mobId = "minecraft:pig";
        } else mobId = canonicalId;
        setChanged();
    }

    public int remainingStackCapacity() {
        return Math.max(0, NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxStack() - stackCount);
    }

    public int tryAddStack(String itemMobId, int requested) {
        if (requested <= 0 || !mobId.equals(itemMobId)) return 0;
        int accepted = Math.min(requested, remainingStackCapacity());
        if (accepted > 0) { stackCount += accepted; setChanged(); }
        return accepted;
    }

    /** Returns true when a portable item contains loot or experience that must not be discarded. */
    public boolean hasPortableContents() {
        return storedExperience > 0 || !pending.isEmpty()
                || storage.stream().anyMatch(stack -> !stack.isEmpty());
    }

    /** Ensures all stored XP can be merged without exceeding the configured cap. */
    public boolean canMergePortableContents(SmartSpawnerBlockEntityCore source) {
        if (source == null) return true;
        long mergedExperience = (long) storedExperience + source.storedExperience;
        return mergedExperience <= NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxExperience();
    }

    /** Transfers portable loot and XP into this block without dropping or duplicating stacks. */
    public boolean mergePortableContents(SmartSpawnerBlockEntityCore source) {
        if (source == null || source == this || !canMergePortableContents(source)) return false;
        storedExperience += source.storedExperience;
        for (ItemStack stack : source.storage) {
            if (!stack.isEmpty()) pending.add(stack.copy());
        }
        for (ItemStack stack : source.pending) {
            if (!stack.isEmpty()) pending.add(stack.copy());
        }
        processPending();
        setChanged();
        return true;
    }

    public void setStackCount(int count) {
        stackCount = Math.max(1, Math.min(NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxStack(), count));
        setChanged();
    }

    public ItemStack getStorageItem(int index) { return index >= 0 && index < storage.size() ? storage.get(index) : ItemStack.EMPTY; }
    public ItemStack removeStorageItem(int index, int count) {
        if (index < 0 || index >= storage.size() || count <= 0) return ItemStack.EMPTY;
        ItemStack result = net.minecraft.world.ContainerHelper.removeItem(storage, index, count);
        if (!result.isEmpty()) { processPending(); setChanged(); }
        return result;
    }
    public void toggleFilterItem(int index) {
        ItemStack stack = getStorageItem(index);
        if (stack.isEmpty()) return;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (!allowedItemIds.add(id)) allowedItemIds.remove(id);
        setChanged();
    }
    public void toggleFilterMode() { filterMode = !filterMode; setChanged(); }

    public void claimExperience(Player player) {
        if (!canAccess(player) || storedExperience <= 0) return;
        int amount = storedExperience;
        storedExperience = 0;
        player.giveExperiencePoints(amount);
        setChanged();
    }

    public void openMainMenu(Player player) {
        String mobName = EntityType.byString(mobId).<String>map(type -> type.getDescription().getString()).orElse(mobId);
        String title = stackCount + " " + mobName + (stackCount == 1 ? " Spawner" : " Spawners");
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new MainMenu(id, inventory, new MainMenuContainer(this, viewer)), Component.literal(title)));
    }

    public void openStorage(Player player, int page) {
        int pages = Math.max(1, Math.min(MAX_STORAGE_PAGES, NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerStoragePages()));
        int selected = Math.max(0, Math.min(pages - 1, page));
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new StorageMenu(id, inventory, new StorageMenuContainer(this, viewer, selected)),
                Component.literal("[" + (selected + 1) + "/" + pages + "] Spawner Storage")));
    }

    public net.minecraft.nbt.CompoundTag createEmptyPortableTag() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("MobId", mobId);
        tag.putInt("StackCount", stackCount);
        tag.putInt("StoredExperience", 0);
        if (ownerId != null) tag.putString("Owner", ownerId.toString());
        tag.putString("OwnerName", ownerName);
        return tag;
    }

    public void spillContents(ServerLevel level) {
        for (int slot = 0; slot < storage.size(); slot++) {
            ItemStack stack = storage.get(slot);
            if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack.copy());
            storage.set(slot, ItemStack.EMPTY);
        }
        for (ItemStack stack : pending) if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack.copy());
        pending.clear();
        if (storedExperience > 0) {
            net.minecraft.world.entity.ExperienceOrb.award(level,
                    net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), storedExperience);
            storedExperience = 0;
        }
        setChanged();
    }

    public void sortStorage() {
        List<ItemStack> nonEmpty = storage.stream().filter(s -> !s.isEmpty())
                .map(ItemStack::copy).sorted(Comparator.comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()))
                .toList();
        for (int i = 0; i < storage.size(); i++) storage.set(i, i < nonEmpty.size() ? nonEmpty.get(i) : ItemStack.EMPTY);
        setChanged();
    }

    @Override public int getContainerSize() { return storageCapacity(); }
    @Override public boolean isEmpty() { return storage.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return getStorageItem(slot); }
    @Override public ItemStack removeItem(int slot, int count) { return removeStorageItem(slot, count); }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= storage.size()) return ItemStack.EMPTY;
        ItemStack result = storage.set(slot, ItemStack.EMPTY); return result;
    }
    @Override public void setItem(int slot, ItemStack stack) { /* Output-only inventory. */ }
    @Override public void setChanged() { super.setChanged(); }
    @Override public void clearContent() { storage.replaceAll(ignored -> ItemStack.EMPTY); pending.clear(); storedExperience = 0; setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public int[] getSlotsForFace(Direction side) { return java.util.stream.IntStream.range(0, storageCapacity()).toArray(); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= 0 && slot < storageCapacity()
                && NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerAllowAutomationExtract()
                && !storage.get(slot).isEmpty();
    }
    @Override public boolean stillValid(Player player) { return !isRemoved() && canAccess(player) && Container.stillValidBlockEntity(this, player); }

    private static ItemStack icon(Item item, String title, String... lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                Component.literal(title).withStyle(style -> style.withItalic(false).withBold(false)));
        List<Component> loreLines = new ArrayList<>(lore.length);
        for (String line : lore) {
            Component loreLine = (Component) Component.literal(line)
                    .withStyle(style -> style.withItalic(false).withBold(false));
            loreLines.add(loreLine);
        }
        stack.set(net.minecraft.core.component.DataComponents.LORE,
                new net.minecraft.world.item.component.ItemLore(loreLines));
        return stack;
    }

    private static final class MainMenu extends ChestMenu {
        MainMenu(int id, Inventory inventory, Container container) { super(NexGensNeoForge.SMART_SPAWNER_MAIN_MENU_TYPE.get(), id, inventory, container, 3); }
        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return false; }
    }

    private static final class MainMenuContainer implements Container {
        private final SmartSpawnerBlockEntityCore spawner;
        private final Player viewer;
        MainMenuContainer(SmartSpawnerBlockEntityCore spawner, Player viewer) { this.spawner = spawner; this.viewer = viewer; }
        @Override public int getContainerSize() { return 27; }
        @Override public boolean isEmpty() { return false; }
        @Override public ItemStack getItem(int slot) {
            String mobName = EntityType.byString(spawner.mobId).<String>map(type -> type.getDescription().getString()).orElse(spawner.mobId);
            return switch (slot) {
                case 11 -> icon(Items.CHEST, "Storage", spawner.storageUsed() + " occupied slots", "Open stored mob drops");
                case 13 -> icon(Items.SPAWNER, mobName, "Mob type: " + mobName, "Stack: " + spawner.stackCount(),
                        "Cycle: " + NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerCycleTicks() + " ticks",
                        "Storage: " + spawner.storageUsed() + " / " + spawner.storageCapacity() + " slots",
                        "Stored experience: " + spawner.storedExperience(), "Estimated kills per cycle: "
                                + NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMinKills() + "-"
                                + NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxKills());
                case 15 -> icon(Items.EXPERIENCE_BOTTLE, "Collect experience: " + spawner.storedExperience(), "Click to collect all stored experience");
                default -> icon(Items.GRAY_STAINED_GLASS_PANE, " ", " ");
            };
        }
        @Override public ItemStack removeItem(int slot, int amount) {
            if (amount <= 0 || !spawner.canAccess(viewer)) return ItemStack.EMPTY;
            if (slot == 11) spawner.openStorage(viewer, 0);
            else if (slot == 15) spawner.claimExperience(viewer);
            return ItemStack.EMPTY;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }
        @Override public void setItem(int slot, ItemStack stack) { }
        @Override public void setChanged() { }
        @Override public void clearContent() { }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
        @Override public boolean stillValid(Player player) { return spawner.stillValid(player); }
    }

    private static final class StorageMenu extends ChestMenu {
        private final StorageMenuContainer backing;
        StorageMenu(int id, Inventory inventory, StorageMenuContainer container) {
            super(NexGensNeoForge.SMART_SPAWNER_STORAGE_MENU_TYPE.get(), id, inventory, container, 6);
            this.backing = container;
        }
        @Override public ItemStack quickMoveStack(Player player, int index) {
            if (index >= 54 || backing.filterMode()) return ItemStack.EMPTY;
            return super.quickMoveStack(player, index);
        }
        @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            int index = this.slots.indexOf(slot);
            return index < 45 && !backing.filterMode() && super.canTakeItemForPickAll(stack, slot);
        }
    }

    private static final class StorageMenuContainer implements Container {
        private final SmartSpawnerBlockEntityCore spawner;
        private final Player viewer;
        private final int page;
        StorageMenuContainer(SmartSpawnerBlockEntityCore spawner, Player viewer, int page) { this.spawner=spawner; this.viewer=viewer; this.page=page; }
        boolean filterMode() { return spawner.filterMode; }
        private int dataIndex(int slot) { return page * SLOTS_PER_PAGE + slot; }
        @Override public int getContainerSize() { return 54; }
        @Override public boolean isEmpty() { return spawner.isEmpty(); }
        @Override public ItemStack getItem(int slot) {
            if (slot >= 0 && slot < 45) return spawner.getStorageItem(dataIndex(slot));
            int pages = Math.max(1, Math.min(MAX_STORAGE_PAGES, NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerStoragePages()));
            return switch (slot) {
                case 45 -> icon(page == 0 ? Items.RED_STAINED_GLASS_PANE : Items.ARROW, "Previous page");
                case 46 -> icon(page >= pages - 1 ? Items.RED_STAINED_GLASS_PANE : Items.ARROW, "Next page");
                case 47 -> icon(Items.HOPPER, "Take all on this page");
                case 48 -> icon(Items.COMPARATOR, "Sort storage alphabetically");
                case 49 -> icon(spawner.filterMode ? Items.HOPPER : Items.COMPARATOR, "Filter: " + (spawner.filterMode ? "ON" : "OFF"),
                        "When enabled, click stored items to allow or block them.", "Allowed items: " + spawner.allowedItemIds.size());
                case 53 -> icon(Items.BARRIER, "Back to Smart Spawner");
                default -> icon(Items.GRAY_STAINED_GLASS_PANE, " ");
            };
        }
        @Override public ItemStack removeItem(int slot, int amount) {
            if (!spawner.canAccess(viewer)) return ItemStack.EMPTY;
            if (slot >= 0 && slot < 45) {
                int index = dataIndex(slot);
                if (spawner.filterMode) { spawner.toggleFilterItem(index); return ItemStack.EMPTY; }
                return spawner.removeStorageItem(index, amount);
            }
            switch (slot) {
                case 45 -> { if (page > 0) spawner.openStorage(viewer, page - 1); }
                case 46 -> { if (page + 1 < NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerStoragePages()) spawner.openStorage(viewer, page + 1); }
                case 47 -> takeAll();
                case 48 -> spawner.sortStorage();
                case 49 -> spawner.toggleFilterMode();
                case 53 -> spawner.openMainMenu(viewer);
                default -> { }
            }
            return ItemStack.EMPTY;
        }
        private void takeAll() {
            for (int slot = 0; slot < SLOTS_PER_PAGE; slot++) {
                int index = dataIndex(slot);
                ItemStack stored = spawner.getStorageItem(index);
                if (stored.isEmpty()) continue;
                ItemStack moving = stored.copy();
                boolean added = viewer.getInventory().add(moving);
                if (!moving.isEmpty()) viewer.drop(moving, false);
                spawner.storage.set(index, ItemStack.EMPTY);
            }
            spawner.processPending();
            spawner.setChanged();
        }
        @Override public ItemStack removeItemNoUpdate(int slot) { return slot >= 0 && slot < 45 ? spawner.removeItemNoUpdate(dataIndex(slot)) : ItemStack.EMPTY; }
        @Override public void setItem(int slot, ItemStack stack) { }
        @Override public void setChanged() { spawner.setChanged(); }
        @Override public void clearContent() { }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
        @Override public boolean stillValid(Player player) { return spawner.stillValid(player); }
    }
}

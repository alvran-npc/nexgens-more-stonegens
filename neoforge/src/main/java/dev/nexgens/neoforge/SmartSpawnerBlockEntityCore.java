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
        // The client renders the mob preview, so it must know the mob type.
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("MobId", mobId);
        return tag;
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
                new SpawnerMenu(id, inventory, this), Component.literal(title)));
    }

    /** Storage is part of the same screen now; the page argument is kept for callers. */
    public void openStorage(Player player, int page) { openMainMenu(player); }

    public int storagePages() {
        return Math.max(1, Math.min(MAX_STORAGE_PAGES, NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerStoragePages()));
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

    /**
     * Custom Smart Spawner menu: header with stats, a toolbar, one 45-slot storage page and the
     * player inventory. The visible page is part of the menu, so paging never closes the screen.
     */
    public static final class SpawnerMenu extends net.minecraft.world.inventory.AbstractContainerMenu {
        public static final int PAGE_SLOTS = SLOTS_PER_PAGE;
        public static final int WIDTH = 176;
        public static final int HEIGHT = 256;
        public static final int STORAGE_X = 8;
        public static final int STORAGE_Y = 72;
        public static final int INVENTORY_X = 8;
        public static final int INVENTORY_Y = 176;
        public static final int HOTBAR_Y = 234;

        public static final int D_PAGE = 0;
        public static final int D_PAGES = 1;
        public static final int D_FILTER = 2;
        public static final int D_STACK = 3;
        public static final int D_USED = 4;
        public static final int D_CAPACITY = 5;
        public static final int D_XP_LOW = 6;       // bits 0-14
        public static final int D_XP_HIGH = 7;      // bits 15-29
        public static final int D_CYCLE_SECONDS = 8;
        public static final int D_MIN_KILLS = 9;
        public static final int D_MAX_KILLS = 10;
        public static final int D_ALLOWED_COUNT = 11;
        public static final int D_MASK_0 = 12;      // allowed-item mask of the visible page, 15 bits each
        public static final int DATA_COUNT = 15;

        public static final int BUTTON_PREVIOUS = 0;
        public static final int BUTTON_NEXT = 1;
        public static final int BUTTON_TAKE_PAGE = 2;
        public static final int BUTTON_SORT = 3;
        public static final int BUTTON_FILTER = 4;
        public static final int BUTTON_CLAIM_XP = 5;
        public static final int BUTTON_FILTER_SLOT_BASE = 64; // 64..108, one per visible slot

        private final SmartSpawnerBlockEntityCore spawner;
        private final net.minecraft.world.inventory.ContainerData data;
        private int page;

        public SpawnerMenu(int id, Inventory inventory) { this(id, inventory, null); }

        public SpawnerMenu(int id, Inventory inventory, SmartSpawnerBlockEntityCore spawner) {
            super(NexGensNeoForge.SMART_SPAWNER_MENU_TYPE.get(), id);
            this.spawner = spawner;
            Container storage = spawner != null ? new PageContainer(spawner, this)
                    : new net.minecraft.world.SimpleContainer(PAGE_SLOTS);
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new StorageSlot(storage, col + row * 9, STORAGE_X + col * 18, STORAGE_Y + row * 18, this));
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
            this.data = spawner != null ? serverData(spawner, this)
                    : new net.minecraft.world.inventory.SimpleContainerData(DATA_COUNT);
            addDataSlots(this.data);
        }

        private static net.minecraft.world.inventory.ContainerData serverData(SmartSpawnerBlockEntityCore sp, SpawnerMenu menu) {
            return new net.minecraft.world.inventory.ContainerData() {
                @Override public int get(int index) {
                    if (index >= D_MASK_0 && index < D_MASK_0 + 3) return allowedMask(sp, menu, index - D_MASK_0);
                    NexGensMachineSettings m = NexGensNeoForge.MACHINE_SETTINGS;
                    return switch (index) {
                        case D_PAGE -> menu.page;
                        case D_PAGES -> sp.storagePages();
                        case D_FILTER -> sp.filterMode ? 1 : 0;
                        case D_STACK -> Math.min(32767, sp.stackCount);
                        case D_USED -> Math.min(32767, sp.storageUsed());
                        case D_CAPACITY -> Math.min(32767, sp.storageCapacity());
                        case D_XP_LOW -> Math.min(1 << 30, sp.storedExperience) & 0x7FFF;
                        case D_XP_HIGH -> (Math.min(1 << 30, sp.storedExperience) >> 15) & 0x7FFF;
                        case D_CYCLE_SECONDS -> Math.min(32767, m.smartSpawnerCycleTicks() / 20);
                        case D_MIN_KILLS -> Math.min(32767, m.smartSpawnerMinKills());
                        case D_MAX_KILLS -> Math.min(32767, m.smartSpawnerMaxKills());
                        case D_ALLOWED_COUNT -> Math.min(32767, sp.allowedItemIds.size());
                        default -> 0;
                    };
                }
                @Override public void set(int index, int value) { }
                @Override public int getCount() { return DATA_COUNT; }
            };
        }

        private static int allowedMask(SmartSpawnerBlockEntityCore sp, SpawnerMenu menu, int word) {
            int mask = 0;
            for (int bit = 0; bit < 15; bit++) {
                int slot = word * 15 + bit;
                if (slot >= PAGE_SLOTS) break;
                ItemStack stack = sp.getStorageItem(menu.page * SLOTS_PER_PAGE + slot);
                if (stack.isEmpty()) continue;
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (sp.allowedItemIds.contains(id)) mask |= 1 << bit;
            }
            return mask;
        }

        public int data(int index) { return data.get(index); }
        public int page() { return data.get(D_PAGE); }
        public boolean filterOn() { return data.get(D_FILTER) != 0; }
        public int storedExperience() { return data.get(D_XP_LOW) | (data.get(D_XP_HIGH) << 15); }
        public boolean isAllowed(int visibleSlot) {
            int word = visibleSlot / 15;
            return word < 3 && (data.get(D_MASK_0 + word) & (1 << (visibleSlot % 15))) != 0;
        }

        @Override
        public boolean clickMenuButton(Player player, int id) {
            if (spawner == null || spawner.isRemoved() || !spawner.canAccess(player)) return false;
            int pages = spawner.storagePages();
            if (id >= BUTTON_FILTER_SLOT_BASE && id < BUTTON_FILTER_SLOT_BASE + PAGE_SLOTS) {
                if (spawner.filterMode) spawner.toggleFilterItem(page * SLOTS_PER_PAGE + (id - BUTTON_FILTER_SLOT_BASE));
                return true;
            }
            switch (id) {
                case BUTTON_PREVIOUS -> page = Math.max(0, page - 1);
                case BUTTON_NEXT -> page = Math.min(pages - 1, page + 1);
                case BUTTON_TAKE_PAGE -> takePage(player);
                case BUTTON_SORT -> spawner.sortStorage();
                case BUTTON_FILTER -> spawner.toggleFilterMode();
                case BUTTON_CLAIM_XP -> spawner.claimExperience(player);
                default -> { return false; }
            }
            return true;
        }

        private void takePage(Player player) {
            for (int slot = 0; slot < SLOTS_PER_PAGE; slot++) {
                int index = page * SLOTS_PER_PAGE + slot;
                ItemStack stored = spawner.getStorageItem(index);
                if (stored.isEmpty()) continue;
                ItemStack moving = stored.copy();
                int before = moving.getCount();
                player.getInventory().add(moving);
                int moved = before - moving.getCount();
                if (moved > 0) spawner.removeStorageItem(index, moved);
            }
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (index < 0 || index >= PAGE_SLOTS || (spawner != null && spawner.filterMode)) return ItemStack.EMPTY;
            Slot slot = this.slots.get(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (!moveItemStackTo(stack, PAGE_SLOTS, PAGE_SLOTS + 36, true)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
            return original;
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return !(slot instanceof StorageSlot) && super.canTakeItemForPickAll(stack, slot);
        }

        @Override
        public boolean stillValid(Player player) {
            return spawner == null || spawner.stillValid(player);
        }

        private static final class StorageSlot extends Slot {
            private final SpawnerMenu menu;
            StorageSlot(Container container, int index, int x, int y, SpawnerMenu menu) {
                super(container, index, x, y);
                this.menu = menu;
            }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) {
                return menu.spawner == null ? true : !menu.spawner.filterMode;
            }
        }
    }

    /** Server-side view of the currently visible storage page. Take-only. */
    private static final class PageContainer implements Container {
        private final SmartSpawnerBlockEntityCore spawner;
        private final SpawnerMenu menu;
        PageContainer(SmartSpawnerBlockEntityCore spawner, SpawnerMenu menu) { this.spawner = spawner; this.menu = menu; }
        private int index(int slot) { return menu.page * SLOTS_PER_PAGE + slot; }
        @Override public int getContainerSize() { return SLOTS_PER_PAGE; }
        @Override public boolean isEmpty() { return spawner.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot < 0 || slot >= SLOTS_PER_PAGE ? ItemStack.EMPTY : spawner.getStorageItem(index(slot)); }
        @Override public ItemStack removeItem(int slot, int amount) { return slot < 0 || slot >= SLOTS_PER_PAGE ? ItemStack.EMPTY : spawner.removeStorageItem(index(slot), amount); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return slot < 0 || slot >= SLOTS_PER_PAGE ? ItemStack.EMPTY : spawner.removeItemNoUpdate(index(slot)); }
        @Override public void setItem(int slot, ItemStack stack) { /* output-only */ }
        @Override public void setChanged() { spawner.setChanged(); }
        @Override public boolean stillValid(Player player) { return spawner.stillValid(player); }
        @Override public void clearContent() { }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    }
}

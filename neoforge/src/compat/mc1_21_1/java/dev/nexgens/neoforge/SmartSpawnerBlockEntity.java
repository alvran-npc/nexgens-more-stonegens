package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Minecraft 1.21.1 Smart Spawner persistence adapter. */
public final class SmartSpawnerBlockEntity extends SmartSpawnerBlockEntityCore {
    public SmartSpawnerBlockEntity(BlockPos pos, BlockState state) { super(pos, state); }

    public void loadPortableData(CompoundTag portable, net.minecraft.core.HolderLookup.Provider registries) {
        if (portable == null) return;
        loadAdditional(portable.copy(), registries);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("MobId", mobId);
        tag.putInt("StackCount", stackCount);
        tag.putInt("StoredExperience", storedExperience);
        tag.putInt("TickCounter", tickCounter);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putString("OwnerName", ownerName);
        tag.putBoolean("FilterMode", filterMode);
        tag.putString("AllowedItemIds", String.join(",", allowedItemIds));
        ContainerHelper.saveAllItems(tag, storage, true, registries);
        ListTag pendingTag = new ListTag();
        for (ItemStack stack : pending) pendingTag.add(stack.save(registries));
        tag.put("PendingDrops", pendingTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setMobId(tag.getString("MobId").isBlank() ? "minecraft:pig" : tag.getString("MobId"));
        setStackCount(tag.contains("StackCount") ? tag.getInt("StackCount") : 1);
        storedExperience = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxExperience(), tag.getInt("StoredExperience")));
        tickCounter = Math.max(0, tag.getInt("TickCounter"));
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        if (ownerName.isBlank()) ownerName = "Unknown";
        filterMode = tag.getBoolean("FilterMode");
        allowedItemIds.clear();
        for (String value : tag.getString("AllowedItemIds").split(",")) if (value.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) allowedItemIds.add(value);
        ContainerHelper.loadAllItems(tag, storage, registries);
        pending.clear();
        if (tag.contains("PendingDrops", CompoundTag.TAG_LIST)) {
            ListTag list = tag.getList("PendingDrops", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) ItemStack.parse(registries, list.getCompound(i)).ifPresent(pending::add);
        }
    }
}

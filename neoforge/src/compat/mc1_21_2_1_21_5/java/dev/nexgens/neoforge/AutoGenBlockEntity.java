package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Minecraft 1.21.1-1.21.5 persistence adapter. */
public final class AutoGenBlockEntity extends AutoGenBlockEntityCore {
    public AutoGenBlockEntity(BlockPos pos, BlockState state) {
        super(NexGensNeoForge.AUTO_BE_TYPE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoGenBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || level.isClientSide) return;
        entity.tickServer(serverLevel);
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
    @Override
    protected void applyPortableDataFields(CompoundTag tag) {
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException ignored) {
            mode = Mode.COBBLE;
        }
        ownerName = tag.getString("OwnerName");
        if (ownerName.isBlank()) ownerName = "Unknown";
        int[] legacyUuid = tag.getIntArray("Owner");
        if (legacyUuid.length == 4) {
            ownerId = UUIDUtil.uuidFromIntArray(legacyUuid);
            return;
        }
        String encodedUuid = tag.getString("Owner");
        if (encodedUuid.isBlank()) {
            ownerId = null;
            return;
        }
        try {
            ownerId = java.util.UUID.fromString(encodedUuid);
        } catch (IllegalArgumentException ignored) {
            ownerId = null;
        }
    }

}

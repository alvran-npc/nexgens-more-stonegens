package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Minecraft 1.21.1 Power Core persistence adapter. */
public final class PowerCoreBlockEntity extends PowerCoreBlockEntityCore {
    public PowerCoreBlockEntity(BlockPos pos, BlockState state) { super(pos, state); }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("PowerBuffer", powerBuffer);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putString("OwnerName", ownerName);
        ContainerHelper.saveAllItems(tag, fuelInventory, registries);
        tag.putString("LinkedGenerators", linkedGenerators.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        powerBuffer = Math.max(0, tag.getInt("PowerBuffer"));
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        if (ownerName.isBlank()) ownerName = "Unknown";
        ContainerHelper.loadAllItems(tag, fuelInventory, registries);
        linkedGenerators.clear();
        for (String raw : tag.getString("LinkedGenerators").split(",")) {
            try { if (!raw.isBlank()) linkedGenerators.add(Long.parseLong(raw)); } catch (NumberFormatException ignored) { }
        }
    }
}

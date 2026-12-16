package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;

/** Minecraft 1.21.11 Smart Spawner persistence adapter. */
public final class SmartSpawnerBlockEntity extends SmartSpawnerBlockEntityCore {
    public SmartSpawnerBlockEntity(BlockPos pos, BlockState state) { super(pos, state); }

    public void loadPortableData(CompoundTag portable, HolderLookup.Provider registries) {
        if (portable == null) return;
        loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, portable.copy()));
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("MobId", mobId);
        output.putInt("StackCount", stackCount);
        output.putInt("StoredExperience", storedExperience);
        output.putInt("TickCounter", tickCounter);
        if (ownerId != null) output.store("Owner", UUIDUtil.CODEC, ownerId);
        output.putString("OwnerName", ownerName);
        output.putBoolean("FilterMode", filterMode);
        output.putString("AllowedItemIds", String.join(",", allowedItemIds));
        ContainerHelper.saveAllItems(output, storage, true);
        output.store("PendingDrops", ItemStack.CODEC.listOf(), pending);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setMobId(input.getStringOr("MobId", "minecraft:pig"));
        setStackCount(input.getIntOr("StackCount", 1));
        storedExperience = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.smartSpawnerMaxExperience(), input.getIntOr("StoredExperience", 0)));
        tickCounter = Math.max(0, input.getIntOr("TickCounter", 0));
        ownerId = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("OwnerName", "Unknown");
        if (ownerName.isBlank()) ownerName = "Unknown";
        filterMode = input.getBooleanOr("FilterMode", false);
        allowedItemIds.clear();
        for (String value : input.getStringOr("AllowedItemIds", "").split(",")) if (value.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) allowedItemIds.add(value);
        ContainerHelper.loadAllItems(input, storage);
        pending.clear();
        input.read("PendingDrops", ItemStack.CODEC.listOf()).ifPresent(pending::addAll);
    }
}

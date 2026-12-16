package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Minecraft 1.21.11 Power Core persistence adapter. */
public final class PowerCoreBlockEntity extends PowerCoreBlockEntityCore {
    public PowerCoreBlockEntity(BlockPos pos, BlockState state) { super(pos, state); }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("PowerBuffer", powerBuffer);
        if (ownerId != null) output.putString("Owner", ownerId.toString());
        output.putString("OwnerName", ownerName);
        ContainerHelper.saveAllItems(output, fuelInventory, true);
        output.putString("LinkedGenerators", linkedGenerators.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        powerBuffer = Math.max(0, input.getIntOr("PowerBuffer", 0));
        ownerId = input.getString("Owner").map(value -> { try { return java.util.UUID.fromString(value); } catch (IllegalArgumentException ignored) { return null; } }).orElse(null);
        ownerName = input.getStringOr("OwnerName", "Unknown");
        if (ownerName.isBlank()) ownerName = "Unknown";
        ContainerHelper.loadAllItems(input, fuelInventory);
        linkedGenerators.clear();
        for (String raw : input.getStringOr("LinkedGenerators", "").split(",")) {
            try { if (!raw.isBlank()) linkedGenerators.add(Long.parseLong(raw)); } catch (NumberFormatException ignored) { }
        }
    }
}

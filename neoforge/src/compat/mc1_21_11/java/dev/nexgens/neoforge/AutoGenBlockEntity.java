package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/** Minecraft 1.21.6+ persistence adapter using ValueInput and ValueOutput. */
public final class AutoGenBlockEntity extends AutoGenBlockEntityCore {
    public AutoGenBlockEntity(BlockPos pos, BlockState state) {
        super(NexGensNeoForge.AUTO_BE_TYPE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoGenBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || level.isClientSide()) return;
        entity.tickServer(serverLevel);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("Mode", mode.name());
        if (ownerId != null) output.store("Owner", UUIDUtil.CODEC, ownerId);
        output.putString("OwnerName", ownerName);
        output.putInt("TickCounter", tickCounter);
        output.putInt("Durability", durability);
        output.putDouble("Heat", heat);
        output.putInt("OverheatTicks", overheatTicksRemaining);
        if (powerCorePos != null) output.putLong("PowerCorePos", powerCorePos.asLong());
        output.putString("PowerCoreDimension", powerCoreDimension);
        ContainerHelper.saveAllItems(output, items, true);
        output.store("PendingDrops", ItemStack.CODEC.listOf(), pending);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        try { mode = Mode.valueOf(input.getStringOr("Mode", "COBBLE")); } catch (IllegalArgumentException ignored) { mode = Mode.COBBLE; }
        ownerId = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("OwnerName", "Unknown");
        if (ownerName.isBlank()) ownerName = "Unknown";
        tickCounter = Math.max(0, input.getIntOr("TickCounter", 0));
        durability = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability(),
                input.getIntOr("Durability", NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability())));
        heat = Math.max(0.0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.maxHeat(), input.getDoubleOr("Heat", 0.0)));
        overheatTicksRemaining = Math.max(0, Math.min(NexGensNeoForge.MACHINE_SETTINGS.overheatTicks(), input.getIntOr("OverheatTicks", 0)));
        long corePos = input.getLongOr("PowerCorePos", 0L);
        powerCorePos = input.getStringOr("PowerCoreDimension", "").isBlank() ? null : BlockPos.of(corePos);
        powerCoreDimension = powerCorePos == null ? "" : input.getStringOr("PowerCoreDimension", "");
        ContainerHelper.loadAllItems(input, items);
        pending.clear();
        input.read("PendingDrops", ItemStack.CODEC.listOf()).ifPresent(pending::addAll);
    }
}

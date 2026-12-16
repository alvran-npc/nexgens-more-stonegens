package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/** NeoForge 21.1 item-handler capability bridge. */
public final class NexGensItemCapabilities {
    private NexGensItemCapabilities() { }

    public static void register(RegisterCapabilitiesEvent event, BlockEntityType<AutoGenBlockEntity> type,
                                BlockEntityType<PowerCoreBlockEntity> powerCoreType,
                                BlockEntityType<SmartSpawnerBlockEntity> smartSpawnerType) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type,
                (blockEntity, side) -> blockEntity.extractionHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, powerCoreType,
                (blockEntity, side) -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(blockEntity, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, smartSpawnerType,
                (blockEntity, side) -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(blockEntity, side));
    }

    public static IItemHandler getItemHandler(Level level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
    }
}

package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

/** NeoForge 21.11 resource-handler capability bridge, with a legacy view for shared insertion code. */
public final class NexGensItemCapabilities {
    private NexGensItemCapabilities() { }

    public static void register(RegisterCapabilitiesEvent event, BlockEntityType<AutoGenBlockEntity> type,
                                BlockEntityType<PowerCoreBlockEntity> powerCoreType,
                                BlockEntityType<SmartSpawnerBlockEntity> smartSpawnerType) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, type,
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
        event.registerBlockEntity(Capabilities.Item.BLOCK, powerCoreType,
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
        event.registerBlockEntity(Capabilities.Item.BLOCK, smartSpawnerType,
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
    }

    @SuppressWarnings("removal")
    public static IItemHandler getItemHandler(Level level, BlockPos pos, Direction side) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        return handler == null ? null : IItemHandler.of(handler);
    }
}

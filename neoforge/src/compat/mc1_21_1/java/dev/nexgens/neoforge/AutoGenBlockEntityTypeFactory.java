package dev.nexgens.neoforge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Creates the block entity type using the Minecraft 1.21.1 builder API. */
public final class AutoGenBlockEntityTypeFactory {
    private AutoGenBlockEntityTypeFactory() { }

    public static BlockEntityType<AutoGenBlockEntity> create(Block[] blocks) {
        return BlockEntityType.Builder.of(AutoGenBlockEntity::new, blocks).build(null);
    }
}

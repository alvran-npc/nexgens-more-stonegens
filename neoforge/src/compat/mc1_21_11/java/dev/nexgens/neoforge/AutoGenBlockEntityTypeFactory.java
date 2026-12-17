package dev.nexgens.neoforge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Creates the multi-block type using the 1.21.2+ public constructor. */
public final class AutoGenBlockEntityTypeFactory {
    private AutoGenBlockEntityTypeFactory() { }

    public static BlockEntityType<AutoGenBlockEntity> create(Block[] blocks) {
        return new BlockEntityType<>(AutoGenBlockEntity::new, blocks);
    }
}

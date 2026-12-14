package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import java.util.function.Supplier;

/** NeoForge 1.21.2+ registry adapter. RegisterBlock automatically sets the mandatory block ResourceKey. */
public final class NexGensRegistrations {
    private NexGensRegistrations() { }
    public static Supplier<AutoGenBlock> registerBlock(AutoGeneratorType type) {
        return NexGensNeoForge.BLOCKS.registerBlock(type.registryId(),
                properties -> new AutoGenBlock(properties, type),
                BlockBehaviour.Properties.of().strength(50.0F, 1200.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion());
    }
    public static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.registerItem(type.registryId(), properties -> new AutoGenBlockItem(
                block.get(), AutoGenBlockItem.createProperties(type, properties)));
    }
    public static BlockEntityType<AutoGenBlockEntity> createBlockEntityType(Block[] blocks) {
        return AutoGenBlockEntityTypeFactory.create(blocks);
    }
}

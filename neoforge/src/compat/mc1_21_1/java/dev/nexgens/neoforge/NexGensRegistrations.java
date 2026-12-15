package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

/** NeoForge 1.21.1 registry adapter. */
public final class NexGensRegistrations {
    private NexGensRegistrations() { }
    public static Supplier<AutoGenBlock> registerBlock(AutoGeneratorType type) {
        return NexGensNeoForge.BLOCKS.register(type.registryId(), () -> new AutoGenBlock(
                BlockBehaviour.Properties.of().strength(50.0F, 1200.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion(), type));
    }
    public static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.register(type.registryId(), () -> new AutoGenBlockItem(
                block.get(), AutoGenBlockItem.createProperties(type)));
    }
    public static BlockEntityType<AutoGenBlockEntity> createBlockEntityType(Block[] blocks) {
        return AutoGenBlockEntityTypeFactory.create(blocks);
    }
}

package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.BlockItem;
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
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion());
    }
    public static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.registerItem(type.registryId(), properties -> new AutoGenBlockItem(
                block.get(), AutoGenBlockItem.createProperties(type, properties)));
    }
    public static BlockEntityType<AutoGenBlockEntity> createBlockEntityType(Block[] blocks) {
        return AutoGenBlockEntityTypeFactory.create(blocks);
    }
    public static Supplier<PowerCoreBlock> registerPowerCoreBlock() {
        return NexGensNeoForge.BLOCKS.registerBlock("power_core", PowerCoreBlock::new,
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK));
    }
    public static Supplier<Item> registerPowerCoreItem(Supplier<PowerCoreBlock> block) {
        return NexGensNeoForge.ITEMS.registerItem("power_core", properties -> new BlockItem(block.get(), properties));
    }
    public static BlockEntityType<PowerCoreBlockEntity> createPowerCoreBlockEntityType(Block block) {
        return new BlockEntityType<>(PowerCoreBlockEntity::new, java.util.Set.of(block));
    }
    public static Supplier<Item> registerPowerLinkerItem() {
        return NexGensNeoForge.ITEMS.registerItem("power_linker", properties -> new Item(properties.stacksTo(1)));
    }
    public static Supplier<AutoGenBlock> registerNetheriteLegacyBlock() {
        return NexGensNeoForge.BLOCKS.registerBlock("netherite_auto_cobble_nether_gens",
                properties -> new AutoGenBlock(properties, AutoGeneratorType.LEGACY, true),
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion());
    }
    public static Supplier<Item> registerNetheriteLegacyItem(Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.registerItem("netherite_auto_cobble_nether_gens",
                properties -> new AutoGenBlockItem(block.get(), AutoGenBlockItem.createNetheriteProperties(properties)));
    }

    public static Supplier<SmartSpawnerBlock> registerSmartSpawnerBlock() {
        return NexGensNeoForge.BLOCKS.registerBlock("smart_spawner", SmartSpawnerBlock::new,
                BlockBehaviour.Properties.of().strength(3.0F, 1200.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion());
    }
    public static Supplier<Item> registerSmartSpawnerItem(Supplier<SmartSpawnerBlock> block) {
        return NexGensNeoForge.ITEMS.registerItem("smart_spawner", properties -> new BlockItem(block.get(), properties.stacksTo(1)));
    }
    public static BlockEntityType<SmartSpawnerBlockEntity> createSmartSpawnerBlockEntityType(Block block) {
        return new BlockEntityType<>(SmartSpawnerBlockEntity::new, new Block[] { block });
    }
}

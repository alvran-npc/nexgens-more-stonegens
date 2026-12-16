package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.BlockItem;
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
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion(), type));
    }
    public static Supplier<Item> registerItem(AutoGeneratorType type, Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.register(type.registryId(), () -> new AutoGenBlockItem(
                block.get(), AutoGenBlockItem.createProperties(type)));
    }
    public static BlockEntityType<AutoGenBlockEntity> createBlockEntityType(Block[] blocks) {
        return AutoGenBlockEntityTypeFactory.create(blocks);
    }
    public static Supplier<PowerCoreBlock> registerPowerCoreBlock() {
        return NexGensNeoForge.BLOCKS.register("power_core", () -> new PowerCoreBlock(
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK)));
    }
    public static Supplier<Item> registerPowerCoreItem(Supplier<PowerCoreBlock> block) {
        return NexGensNeoForge.ITEMS.register("power_core", () -> new BlockItem(block.get(), new Item.Properties()));
    }
    public static BlockEntityType<PowerCoreBlockEntity> createPowerCoreBlockEntityType(Block block) {
        return BlockEntityType.Builder.of(PowerCoreBlockEntity::new, block).build(null);
    }
    public static Supplier<Item> registerPowerLinkerItem() {
        return NexGensNeoForge.ITEMS.register("power_linker", () -> new Item(new Item.Properties().stacksTo(1)));
    }
    public static Supplier<AutoGenBlock> registerNetheriteLegacyBlock() {
        return NexGensNeoForge.BLOCKS.register("netherite_auto_cobble_nether_gens", () -> new AutoGenBlock(
                BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion(), AutoGeneratorType.LEGACY, true));
    }
    public static Supplier<Item> registerNetheriteLegacyItem(Supplier<AutoGenBlock> block) {
        return NexGensNeoForge.ITEMS.register("netherite_auto_cobble_nether_gens", () -> new AutoGenBlockItem(
                block.get(), AutoGenBlockItem.createNetheriteProperties()));
    }

    public static Supplier<SmartSpawnerBlock> registerSmartSpawnerBlock() {
        return NexGensNeoForge.BLOCKS.register("smart_spawner", () -> new SmartSpawnerBlock(
                BlockBehaviour.Properties.of().strength(3.0F, 1200.0F).sound(SoundType.METAL)
                        .pushReaction(PushReaction.BLOCK).noOcclusion()));
    }
    public static Supplier<Item> registerSmartSpawnerItem(Supplier<SmartSpawnerBlock> block) {
        return NexGensNeoForge.ITEMS.register("smart_spawner", () -> new BlockItem(block.get(), new Item.Properties().stacksTo(1)));
    }
    public static BlockEntityType<SmartSpawnerBlockEntity> createSmartSpawnerBlockEntityType(Block block) {
        return BlockEntityType.Builder.of(SmartSpawnerBlockEntity::new, block).build(null);
    }
}

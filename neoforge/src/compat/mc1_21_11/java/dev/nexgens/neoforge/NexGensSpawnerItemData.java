package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;

/** Minecraft 1.21.11 typed block-entity component adapter for spawner items. */
final class NexGensSpawnerItemData {
    private NexGensSpawnerItemData() { }

    static void set(ItemStack stack, CompoundTag blockEntityData) {
        stack.set(DataComponents.BLOCK_ENTITY_DATA,
                TypedEntityData.of(BlockEntityType.MOB_SPAWNER, blockEntityData));
    }

    static String mobId(ItemStack stack) {
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) return "minecraft:pig";
        CompoundTag root = data.copyTagWithoutId();
        CompoundTag spawnData = root.getCompoundOrEmpty("SpawnData");
        CompoundTag entity = spawnData.getCompoundOrEmpty("entity");
        return entity.getString("id")
                .filter(id -> !id.isBlank())
                .orElse("minecraft:pig");
    }
}

package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Minecraft 1.21.1 spawner item block-entity component adapter. */
final class NexGensSpawnerItemData {
    private NexGensSpawnerItemData() { }

    static void set(ItemStack stack, CompoundTag blockEntityData) {
        CompoundTag portable = blockEntityData.copy();
        portable.putString("id", "minecraft:mob_spawner");
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(portable));
    }

    static String mobId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) return "minecraft:pig";
        CompoundTag root = data.copyTag();
        CompoundTag spawnData = root.getCompound("SpawnData");
        CompoundTag entity = spawnData.getCompound("entity");
        String id = entity.getString("id");
        return id == null || id.isBlank() ? "minecraft:pig" : id;
    }
}

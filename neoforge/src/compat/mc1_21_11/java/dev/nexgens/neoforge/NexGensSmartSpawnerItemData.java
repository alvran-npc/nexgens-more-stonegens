package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;

/** Portable Smart Spawner block-entity data adapter for Minecraft 1.21.11. */
final class NexGensSmartSpawnerItemData {
    private NexGensSmartSpawnerItemData() { }
    static void set(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(NexGensNeoForge.SMART_SPAWNER_BE_TYPE.get(), tag));
    }
    static CompoundTag get(ItemStack stack) {
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? new CompoundTag() : data.copyTagWithoutId();
    }
    static void setMobAndCount(ItemStack stack, String mobId, int count) {
        CompoundTag tag = get(stack);
        tag.putString("MobId", mobId);
        tag.putInt("StackCount", count);
        set(stack, tag);
    }
}

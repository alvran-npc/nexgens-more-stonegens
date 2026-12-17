package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Portable Smart Spawner block-entity data adapter for Minecraft 1.21.1. */
final class NexGensSmartSpawnerItemData {
    private NexGensSmartSpawnerItemData() { }
    static void set(ItemStack stack, CompoundTag tag) {
        // BLOCK_ENTITY_DATA must carry the block-entity id on 1.21.1 or the stack cannot be saved/loaded.
        CompoundTag withId = tag.copy();
        withId.putString("id", "nexgens:smart_spawner");
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(withId));
    }
    static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
    static void setMobAndCount(ItemStack stack, String mobId, int count) {
        CompoundTag tag = get(stack);
        tag.putString("MobId", mobId);
        tag.putInt("StackCount", count);
        set(stack, tag);
    }
}

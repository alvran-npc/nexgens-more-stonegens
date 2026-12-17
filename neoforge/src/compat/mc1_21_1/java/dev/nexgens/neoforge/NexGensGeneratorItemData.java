package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Portable generator state (mode, heat, cooldown) stored in the plain CUSTOM_DATA component.
 * It deliberately avoids BLOCK_ENTITY_DATA: on 1.21.1 that component must carry a block-entity
 * "id" or the stack cannot be saved or loaded, which is what made generator items break.
 */
final class NexGensGeneratorItemData {
    private static final String ROOT = "NexGensGenerator";
    private NexGensGeneratorItemData() { }

    static void write(ItemStack stack, CompoundTag tag) {
        CompoundTag root = new CompoundTag();
        root.put(ROOT, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    static CompoundTag read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return new CompoundTag();
        CompoundTag root = data.copyTag();
        return root.contains(ROOT) ? root.getCompound(ROOT) : new CompoundTag();
    }

    static String string(CompoundTag tag, String key, String fallback) {
        return tag.contains(key) ? tag.getString(key) : fallback;
    }

    static double decimal(CompoundTag tag, String key, double fallback) {
        return tag.contains(key) ? tag.getDouble(key) : fallback;
    }

    static int integer(CompoundTag tag, String key, int fallback) {
        return tag.contains(key) ? tag.getInt(key) : fallback;
    }
}

package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;

/** Reads portable generator data using the typed block-entity component in 1.21.11. */
final class NexGensGeneratorItemData {
    private NexGensGeneratorItemData() { }

    static CompoundTag get(ItemStack stack) {
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? new CompoundTag() : data.copyTagWithoutId();
    }

    static int getIntOr(CompoundTag tag, String key, int fallback) {
        return tag.getIntOr(key, fallback);
    }
}

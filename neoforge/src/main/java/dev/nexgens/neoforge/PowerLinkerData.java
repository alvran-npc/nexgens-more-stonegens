package dev.nexgens.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Stores one selected Power Core on a Power Linker item. */
final class PowerLinkerData {
    private static final String X = "SelectedCoreX";
    private static final String Y = "SelectedCoreY";
    private static final String Z = "SelectedCoreZ";
    private static final String DIMENSION = "SelectedCoreDimension";
    private PowerLinkerData() { }

    record Selection(BlockPos pos, String dimension) { }

    static void set(ItemStack stack, BlockPos pos, String dimension) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(X, pos.getX()); tag.putInt(Y, pos.getY()); tag.putInt(Z, pos.getZ());
        tag.putString(DIMENSION, dimension);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    static Selection get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        if (!tag.contains(DIMENSION) || !tag.contains(X) || !tag.contains(Y) || !tag.contains(Z)) return null;
        String dimension = NexGensNbtAccess.getString(tag, DIMENSION, "");
        if (dimension.isBlank()) return null;
        return new Selection(new BlockPos(
                NexGensNbtAccess.getInt(tag, X, 0),
                NexGensNbtAccess.getInt(tag, Y, 0),
                NexGensNbtAccess.getInt(tag, Z, 0)), dimension);
    }

    static void clear(ItemStack stack) {
        stack.remove(DataComponents.CUSTOM_DATA);
    }
}

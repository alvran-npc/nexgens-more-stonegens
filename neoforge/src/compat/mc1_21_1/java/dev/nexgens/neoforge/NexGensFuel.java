package dev.nexgens.neoforge;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;

/** Furnace fuel lookup for NeoForge 21.1. */
final class NexGensFuel {
    private NexGensFuel() { }
    static int burnTime(ItemStack stack, net.minecraft.server.level.ServerLevel level) {
        return ((IItemStackExtension) (Object) stack).getBurnTime(RecipeType.SMELTING);
    }
    static ItemStack remainder(ItemStack oneFuel) {
        return ((IItemStackExtension) (Object) oneFuel).getCraftingRemainingItem();
    }
}

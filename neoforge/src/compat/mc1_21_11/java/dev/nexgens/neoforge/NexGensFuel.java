package dev.nexgens.neoforge;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;

/** Furnace fuel lookup for NeoForge 21.11 using the server's FuelValues data map. */
final class NexGensFuel {
    private NexGensFuel() { }
    static int burnTime(ItemStack stack, net.minecraft.server.level.ServerLevel level) {
        if (stack == null || !stack.is(net.minecraft.world.item.Items.COAL)) return 0;
        return ((IItemStackExtension) (Object) stack).getBurnTime(RecipeType.SMELTING, level.fuelValues());
    }
    static ItemStack remainder(ItemStack oneFuel) {
        // Coal is the only accepted fuel and has no container remainder.
        return ItemStack.EMPTY;
    }
}

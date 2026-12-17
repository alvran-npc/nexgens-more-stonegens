package dev.nexgens.neoforge.mixin;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the vanilla shaped Netherite recipe in the normal Crafting Table, but hides
 * its result until the two Netherite Block slots contain four each and the center
 * Diamond Auto Generator slot contains two.
 */
@Mixin(value = CraftingMenu.class, remap = false)
public abstract class NetheriteCraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"), remap = false)
    private static void nexgens$requireCountedNetheriteIngredients(
            AbstractContainerMenu menu,
            ServerLevel level,
            Player player,
            CraftingContainer craftSlots,
            ResultContainer resultSlots,
            RecipeHolder<CraftingRecipe> recipe,
            CallbackInfo ci) {
        ItemStack result = resultSlots.getItem(0);
        if (!result.is(NexGensNeoForge.NETHERITE_ITEM.get())) return;
        if (!NexGensNeoForge.hasNetheriteCraftingCounts(craftSlots)) {
            resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }
}

package dev.nexgens.neoforge.mixin;

import dev.nexgens.neoforge.recipe.NetheriteAutoGeneratorRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Prevents the count-sensitive Netherite recipe from being used by vanilla's one-item-per-slot Crafter. */
@Mixin(value = CrafterBlock.class, remap = false)
public abstract class CrafterBlockMixin {
    @Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true, remap = false)
    private static void nexgens$excludeCountedRecipeFromCrafter(
            ServerLevel level,
            CraftingInput input,
            CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
        Optional<RecipeHolder<CraftingRecipe>> result = cir.getReturnValue();
        if (result.isPresent() && result.orElseThrow().value() instanceof NetheriteAutoGeneratorRecipe) {
            cir.setReturnValue(Optional.empty());
        }
    }
}

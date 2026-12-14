package dev.nexgens.neoforge.recipe;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.level.Level;

/** Count-sensitive Netherite Auto Generator recipe for Minecraft 1.21.2+. */
public final class NetheriteAutoGeneratorRecipe extends CustomRecipe {
    public static final RecipeSerializer<NetheriteAutoGeneratorRecipe> SERIALIZER =
            new CustomRecipe.Serializer<>(NetheriteAutoGeneratorRecipe::new);
    public NetheriteAutoGeneratorRecipe(CraftingBookCategory category) { super(category); }
    @Override public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3 || input.size() != 9) return false;
        return isTintedGlass(input.getItem(0)) && isTintedGlass(input.getItem(1)) && isTintedGlass(input.getItem(2))
                && isAtLeast(input.getItem(3), Items.NETHERITE_BLOCK, 4)
                && isAtLeast(input.getItem(4), NexGensNeoForge.DIAMOND_ITEM.get(), 2)
                && isAtLeast(input.getItem(5), Items.NETHERITE_BLOCK, 4)
                && isAtLeast(input.getItem(6), Items.OBSIDIAN, 1)
                && isAtLeast(input.getItem(7), Items.OBSIDIAN, 1)
                && isAtLeast(input.getItem(8), Items.OBSIDIAN, 1);
    }
    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return new ItemStack(NexGensNeoForge.NETHERITE_ITEM.get());
    }
    @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return SERIALIZER; }
    /**
     * This recipe has stack-count requirements (4 blocks in each F slot and 2 generators in O).
     * Vanilla recipe-book placement only models one ingredient per slot, so it must not auto-place
     * an incomplete version of this recipe. Manual crafting still uses matches() normally.
     */
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }

    @Override public boolean isSpecial() { return true; }
    private static boolean isTintedGlass(ItemStack stack) { return !stack.isEmpty() && stack.is(Items.TINTED_GLASS); }
    private static boolean isAtLeast(ItemStack stack, Item item, int count) { return stack.is(item) && stack.getCount() >= count; }
}

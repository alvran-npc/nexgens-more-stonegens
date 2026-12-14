package dev.nexgens.neoforge.recipe;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/** Count-sensitive Netherite Auto Generator recipe. */
public final class NetheriteAutoGeneratorRecipe extends CustomRecipe {
    public static final RecipeSerializer<NetheriteAutoGeneratorRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(NetheriteAutoGeneratorRecipe::new);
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
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(NexGensNeoForge.NETHERITE_ITEM.get());
    }
    /**
     * The recipe needs a non-empty ingredient list so vanilla does not classify it as incomplete.
     * Exact stack counts remain enforced by matches() and are consumed by CraftingResultSlotMixin.
     */
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (int i = 0; i < 3; i++) ingredients.add(Ingredient.of(Items.TINTED_GLASS));
        ingredients.add(Ingredient.of(Items.NETHERITE_BLOCK));
        ingredients.add(Ingredient.of(NexGensNeoForge.DIAMOND_ITEM.get()));
        ingredients.add(Ingredient.of(Items.NETHERITE_BLOCK));
        for (int i = 0; i < 3; i++) ingredients.add(Ingredient.of(Items.OBSIDIAN));
        return ingredients;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 3 && height >= 3; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    private static boolean isTintedGlass(ItemStack stack) { return !stack.isEmpty() && stack.is(Items.TINTED_GLASS); }
    private static boolean isAtLeast(ItemStack stack, Item item, int count) { return stack.is(item) && stack.getCount() >= count; }
}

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
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/** The Netherite Auto Generator recipe enforces stack counts per occupied grid slot. */
public final class NetheriteAutoGeneratorRecipe extends CustomRecipe {
    public static final RecipeSerializer<NetheriteAutoGeneratorRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(NetheriteAutoGeneratorRecipe::new);

    public NetheriteAutoGeneratorRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3 || input.size() != 9) return false;
        return isGlass(input.getItem(0)) && isGlass(input.getItem(1)) && isGlass(input.getItem(2))
                && isAtLeast(input.getItem(3), Items.NETHERITE_BLOCK, 4)
                && isAtLeast(input.getItem(4), NexGensNeoForge.DIAMOND_ITEM.get(), 2)
                && isAtLeast(input.getItem(5), Items.NETHERITE_BLOCK, 4)
                && isAtLeast(input.getItem(6), Items.OBSIDIAN, 1)
                && isAtLeast(input.getItem(7), Items.OBSIDIAN, 1)
                && isAtLeast(input.getItem(8), Items.OBSIDIAN, 1);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return new ItemStack(NexGensNeoForge.NETHERITE_ITEM.get());
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(NexGensNeoForge.NETHERITE_ITEM.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private static boolean isGlass(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TINTED_GLASS);
    }

    private static boolean isAtLeast(ItemStack stack, Item item, int count) {
        return stack.is(item) && stack.getCount() >= count;
    }
}

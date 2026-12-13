package dev.nexgens.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.component.ItemLore;
import java.util.List;

/** Applies owner and mode data preserved on the portable generator item. */
public final class AutoGenBlockItem extends BlockItem {
    public AutoGenBlockItem(AutoGenBlock block, Item.Properties properties) {
        super(block, properties);
    }

    public static Item.Properties createProperties() {
        Component displayName = Component.literal("Auto Cobble Nether Gens")
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withItalic(false).withBold(false));
        ItemLore lore = new ItemLore(List.of(
                Component.literal("A compact, self-contained resource generator.")
                        .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false).withBold(false)),
                Component.literal("Switch between Cobble and Nether production.")
                        .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false).withBold(false)),
                Component.literal("Right-click to manage modes and collect resources.")
                        .withStyle(style -> style.withColor(ChatFormatting.DARK_GRAY).withItalic(false).withBold(false))
        ));
        return new Item.Properties()
                .component(DataComponents.CUSTOM_NAME, displayName)
                .component(DataComponents.LORE, lore);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player,
                                                   ItemStack stack, BlockState state) {
        boolean vanillaResult = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null && level.getBlockEntity(pos) instanceof AutoGenBlockEntity generator) {
            CompoundTag tag = data.copyTag();
            generator.applyPortableData(tag);
            return true;
        }
        return vanillaResult;
    }
}

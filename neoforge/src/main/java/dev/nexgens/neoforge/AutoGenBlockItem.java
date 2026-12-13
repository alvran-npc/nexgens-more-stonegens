package dev.nexgens.neoforge;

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

/** Applies owner and mode data preserved on a portable generator item. */
public final class AutoGenBlockItem extends BlockItem {
    public AutoGenBlockItem(AutoGenBlock block, Item.Properties properties) {
        super(block, properties);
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

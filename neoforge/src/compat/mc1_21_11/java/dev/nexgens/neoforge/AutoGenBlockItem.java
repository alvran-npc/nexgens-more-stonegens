package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * Generator block item. Name comes from the language file and the description lines are added by
 * the tooltip event, so nothing here depends on data components that can be lost or stripped.
 */
public final class AutoGenBlockItem extends BlockItem {
    public AutoGenBlockItem(AutoGenBlock block, Item.Properties properties) { super(block, properties); }

    public static Item.Properties createProperties(AutoGeneratorType type, Item.Properties properties) {
        return properties.useBlockDescriptionPrefix().rarity(Rarity.RARE);
    }
}

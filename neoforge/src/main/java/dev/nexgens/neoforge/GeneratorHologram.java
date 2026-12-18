package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Which block floats above each generator as its rotating display. */
public final class GeneratorHologram {
    private GeneratorHologram() { }

    public static Item item(AutoGeneratorType type, AutoGenBlockEntityCore.Mode mode) {
        return switch (type) {
            case LEGACY -> mode == AutoGenBlockEntityCore.Mode.NETHER ? Items.NETHERRACK : Items.COBBLESTONE;
            case STONE -> Items.STONE;
            case COAL -> Items.COAL_BLOCK;
            case COPPER -> Items.COPPER_BLOCK;
            case IRON -> Items.IRON_BLOCK;
            case LAPIS -> Items.LAPIS_BLOCK;
            case GOLD -> Items.GOLD_BLOCK;
            case AMETHYST -> Items.AMETHYST_BLOCK;
            case DIAMOND -> Items.DIAMOND_BLOCK;
            case EMERALD -> Items.EMERALD_BLOCK;
            case NETHERITE -> Items.NETHERITE_BLOCK;
        };
    }
}

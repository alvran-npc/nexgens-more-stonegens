package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** Tooltip description for generator items. Built at display time so it can never be lost with the item. */
final class GeneratorLore {
    private GeneratorLore() { }

    static List<Component> lines(AutoGeneratorType type) {
        String description = switch (type) {
            case LEGACY -> "Switches between Overworld Cobble and Nether Basalt generation.";
            case STONE -> "Produces stone and common underground stone variants.";
            case COAL -> "Produces coal over time.";
            case COPPER -> "Produces raw copper.";
            case IRON -> "Produces raw iron and iron nuggets.";
            case LAPIS -> "Produces lapis lazuli.";
            case GOLD -> "Produces raw gold and gold nuggets.";
            case AMETHYST -> "Produces amethyst shards.";
            case DIAMOND -> "Produces diamonds over time.";
            case EMERALD -> "Produces emeralds over time.";
            case NETHERITE -> "Produces Ancient Debris and Netherite Scrap.";
        };
        String timing = type.isSpecialized()
                ? String.format(Locale.ROOT, "One output every %.0f seconds.", type.productionIntervalSeconds())
                : "Production speed follows the server configuration.";
        return List.of(
                Component.literal(description).withStyle(ChatFormatting.GRAY),
                Component.literal(timing).withStyle(ChatFormatting.YELLOW),
                Component.literal("Put Ice in the coolant slot to cool it down.").withStyle(ChatFormatting.AQUA),
                Component.literal("Place it, then right-click to open the machine.").withStyle(ChatFormatting.DARK_GRAY));
    }
}

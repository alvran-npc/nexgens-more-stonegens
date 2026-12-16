package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/** Named generator item with player-facing descriptions and production-time lore. */
public final class AutoGenBlockItem extends BlockItem {
    public AutoGenBlockItem(AutoGenBlock block, Item.Properties properties) { super(block, properties); }
    public static Item.Properties createNetheriteProperties(Item.Properties properties) {
        Component name = Component.literal("Netherite Auto Cobble Nether Gens")
                .withStyle(style -> style.withColor(ChatFormatting.LIGHT_PURPLE).withItalic(false).withBold(false));
        ItemLore lore = new ItemLore(List.of(
                Component.literal("An upgraded Auto Cobble Nether Gens.").withStyle(style -> style.withItalic(false).withBold(false)),
                Component.literal("Never loses durability.").withStyle(style -> style.withColor(ChatFormatting.GREEN).withItalic(false).withBold(false)),
                Component.literal("Still requires Power Core energy when power is enabled.").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false).withBold(false))));
        return properties.useBlockDescriptionPrefix().component(DataComponents.CUSTOM_NAME, name).component(DataComponents.LORE, lore);
    }

    public static Item.Properties createProperties(AutoGeneratorType type, Item.Properties properties) {
        String line = switch (type) {
            case LEGACY -> "Switches between Overworld Cobble and Nether Basalt generation modes.";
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
        Component name = Component.literal(type.displayName())
                .withStyle(style -> style.withColor(ChatFormatting.AQUA).withItalic(false).withBold(false));
        String productionLine = type.isSpecialized()
                ? String.format(java.util.Locale.ROOT, "Production time: %.0f seconds per output.", type.productionIntervalSeconds())
                : "Production speed follows the server configuration.";
        ItemLore lore = new ItemLore(List.of(
                Component.literal(line).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false).withBold(false)),
                Component.literal(productionLine).withStyle(style -> style.withColor(ChatFormatting.YELLOW).withItalic(false).withBold(false)),
                Component.literal("Place the generator and collect its output from the storage.")
                        .withStyle(style -> style.withColor(ChatFormatting.DARK_GRAY).withItalic(false).withBold(false))
        ));
        return properties.useBlockDescriptionPrefix().component(DataComponents.CUSTOM_NAME, name).component(DataComponents.LORE, lore);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player,
                                                   ItemStack stack, BlockState state) {
        boolean vanillaResult = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null && level.getBlockEntity(pos) instanceof AutoGenBlockEntity generator) {
            CompoundTag tag = data.copyTagWithoutId();
            String mode = tag.getString("Mode").orElse("COBBLE");
            String ownerId = tag.getString("Owner").orElse("");
            String ownerName = tag.getString("OwnerName").orElse("Unknown");
            int durability = tag.getIntOr("Durability", NexGensNeoForge.MACHINE_SETTINGS.maxGeneratorDurability());
            double heat = tag.getDoubleOr("Heat", 0.0);
            int overheat = tag.getIntOr("OverheatTicks", 0);
            String corePos = tag.getLong("PowerCorePos").stream().map(String::valueOf).findFirst().orElse("");
            String coreDimension = tag.getStringOr("PowerCoreDimension", "");
            generator.applyPortableData(mode, ownerId, ownerName, durability, heat, overheat, corePos, coreDimension);
            return true;
        }
        return vanillaResult;
    }
}

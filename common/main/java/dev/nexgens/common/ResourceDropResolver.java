package dev.nexgens.common;

import java.util.Optional;

/** Maps vanilla ore block IDs to the resource item produced by Auto Generator BLOCK mode. */
public final class ResourceDropResolver {
    private ResourceDropResolver() { }

    public record ResourceDrop(String itemId, int count) {
        public ResourceDrop {
            if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("itemId cannot be blank");
            if (count < 1 || count > 64) throw new IllegalArgumentException("count must be between 1 and 64");
        }
    }

    /**
     * Returns the resource equivalent for a vanilla ore block. Custom namespaces are not
     * guessed: callers should fall back to the original block item to preserve modded drops.
     */
    public static Optional<ResourceDrop> resolve(String blockId) {
        if (blockId == null || blockId.isBlank()) return Optional.empty();
        String normalized = blockId.trim();
        int separator = normalized.indexOf(':');
        String namespace = separator < 0 ? "minecraft" : normalized.substring(0, separator);
        String path = separator < 0 ? normalized : normalized.substring(separator + 1);
        if (!"minecraft".equals(namespace) || path.isBlank()) return Optional.empty();
        if (path.startsWith("deepslate_")) path = path.substring("deepslate_".length());

        return switch (path) {
            case "coal_ore" -> Optional.of(new ResourceDrop("minecraft:coal", 1));
            case "copper_ore" -> Optional.of(new ResourceDrop("minecraft:raw_copper", 1));
            case "iron_ore" -> Optional.of(new ResourceDrop("minecraft:raw_iron", 1));
            case "gold_ore" -> Optional.of(new ResourceDrop("minecraft:raw_gold", 1));
            case "lapis_ore" -> Optional.of(new ResourceDrop("minecraft:lapis_lazuli", 1));
            case "redstone_ore" -> Optional.of(new ResourceDrop("minecraft:redstone", 1));
            case "diamond_ore" -> Optional.of(new ResourceDrop("minecraft:diamond", 1));
            case "emerald_ore" -> Optional.of(new ResourceDrop("minecraft:emerald", 1));
            case "nether_quartz_ore" -> Optional.of(new ResourceDrop("minecraft:quartz", 1));
            // Four nuggets are the average unenchanted drop from vanilla Nether Gold Ore.
            case "nether_gold_ore" -> Optional.of(new ResourceDrop("minecraft:gold_nugget", 4));
            // Ancient Debris has no separate raw resource item.
            case "ancient_debris" -> Optional.of(new ResourceDrop("minecraft:ancient_debris", 1));
            default -> Optional.empty();
        };
    }
}

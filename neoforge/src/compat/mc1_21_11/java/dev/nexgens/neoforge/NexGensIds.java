package dev.nexgens.neoforge;

import net.minecraft.resources.Identifier;

/** Resource identifier compatibility for Minecraft 1.21.11. */
final class NexGensIds {
    private NexGensIds() { }

    static Identifier tryParse(String value) {
        return Identifier.tryParse(value);
    }

    static Identifier fromNamespaceAndPath(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}

package dev.nexgens.neoforge;

import net.minecraft.resources.ResourceLocation;

/** Resource identifier compatibility for Minecraft 1.21.1-1.21.10. */
final class NexGensIds {
    private NexGensIds() { }

    static ResourceLocation tryParse(String value) {
        return ResourceLocation.tryParse(value);
    }

    static ResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}

package dev.nexgens.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Resource identifier compatibility for Minecraft 1.21.1-1.21.5. */
final class NexGensIds {
    private NexGensIds() { }

    static ResourceLocation tryParse(String value) {
        return ResourceLocation.tryParse(value);
    }

    static ResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    static String canonicalEntityTypeId(String value) {
        ResourceLocation id = tryParse(value);
        if (id == null || BuiltInRegistries.ENTITY_TYPE.getOptional(id).isEmpty()) return null;
        return id.toString();
    }
}

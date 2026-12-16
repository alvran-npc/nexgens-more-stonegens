package dev.nexgens.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Item registry lookup adapter for version-specific identifier types. */
final class NexGensItems {
    private NexGensItems() { }

    static Item resolveOrAir(String id) {
        var parsed = NexGensIds.tryParse(id);
        return parsed == null
                ? Items.AIR
                : BuiltInRegistries.ITEM.get(parsed).map(reference -> reference.value()).orElse(Items.AIR);
    }
}

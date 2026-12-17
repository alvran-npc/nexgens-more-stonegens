package dev.nexgens.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Keeps collected spawners as vanilla minecraft:spawner items with minimal vanilla and safe custom mob data. */
final class NexGensSpawnerItemData {
    private static final String LEGACY_MOB_ID = "NexGensMobType";
    private NexGensSpawnerItemData() { }

    static void set(ItemStack stack, CompoundTag savedSpawnerData) {
        setMobId(stack, extractMobId(savedSpawnerData));
    }

    static void setMobId(ItemStack stack, String mobId) {
        String safeId = mobId == null || mobId.isBlank() ? "minecraft:pig" : mobId;
        // Retain only the vanilla SpawnData identifier. This keeps the normal spawner tooltip and
        // vanilla operator placement behavior without carrying unrelated block-entity data.
        CompoundTag entity = new CompoundTag();
        entity.putString("id", safeId);
        CompoundTag spawnData = new CompoundTag();
        spawnData.put("entity", entity);
        CompoundTag vanilla = new CompoundTag();
        vanilla.put("SpawnData", spawnData);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityType.MOB_SPAWNER, vanilla));
        // Old NexGens builds stored an extra "Mob Type: ..." line in item lore.
        // Vanilla already renders the mob name from SpawnData, so keep one native line only.
        // Do not attach a NexGens-only item component: the result remains a vanilla
        // minecraft:spawner with only its native mob-type block-entity data.
        stack.remove(DataComponents.CUSTOM_DATA);
        stack.remove(DataComponents.CUSTOM_NAME);
        stack.remove(DataComponents.LORE);
    }

    static void normalize(ItemStack stack) {
        if (!stack.is(net.minecraft.world.item.Items.SPAWNER)) return;
        setMobId(stack, mobId(stack));
    }

    static String mobId(ItemStack stack) {
        // Read the old NexGens-only field once so existing player inventories migrate safely.
        CustomData legacy = stack.get(DataComponents.CUSTOM_DATA);
        if (legacy != null) {
            String oldMobId = legacy.copyTag().getString(LEGACY_MOB_ID)
                    .filter(id -> !id.isBlank()).orElse(null);
            if (oldMobId != null) return oldMobId;
        }
        var vanilla = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return vanilla == null ? "minecraft:pig" : extractMobId(vanilla.copyTagWithoutId());
    }

    private static String extractMobId(CompoundTag root) {
        CompoundTag spawnData = root.getCompoundOrEmpty("SpawnData");
        CompoundTag entity = spawnData.getCompoundOrEmpty("entity");
        return entity.getString("id").filter(id -> !id.isBlank()).orElse("minecraft:pig");
    }
}

package dev.nexgens.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Cached entity/loot-table resolver and non-spawned probe factory for mc1_21_11. */
final class NexGensSmartSpawnerLoot {
    record MobData(EntityType<?> entityType, ResourceKey<LootTable> lootTable) { }
    private static final ConcurrentMap<String, Optional<MobData>> CACHE = new ConcurrentHashMap<>();
    private NexGensSmartSpawnerLoot() { }

    static MobData resolve(String mobId) {
        if (mobId == null || mobId.isBlank()) return null;
        return CACHE.computeIfAbsent(mobId, NexGensSmartSpawnerLoot::lookup).orElse(null);
    }

    private static Optional<MobData> lookup(String mobId) {
        Identifier id = Identifier.tryParse(mobId);
        if (id == null) return Optional.empty();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null) return Optional.empty();
        ResourceKey<LootTable> table = type.getDefaultLootTable().orElse(null);
        return table == null ? Optional.empty() : Optional.of(new MobData(type, table));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static Entity createProbe(EntityType<?> type, ServerLevel level) {
        return (Entity) ((EntityType) type).create(level, EntitySpawnReason.COMMAND);
    }
}

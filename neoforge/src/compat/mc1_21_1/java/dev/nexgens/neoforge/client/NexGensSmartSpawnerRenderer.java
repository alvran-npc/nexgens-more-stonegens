package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.SmartSpawnerBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import java.util.Map;
import java.util.WeakHashMap;

/** Client-only rotating mob preview. Cached probe entities are never added to a level. */
public final class NexGensSmartSpawnerRenderer implements BlockEntityRenderer<SmartSpawnerBlockEntity> {
    private final EntityRenderDispatcher entityRenderer;
    private final Map<SmartSpawnerBlockEntity, DisplayEntity> displayEntities = new WeakHashMap<>();

    public NexGensSmartSpawnerRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.getEntityRenderer();
    }

    @Override
    public void render(SmartSpawnerBlockEntity blockEntity, float partialTick,
                       com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        if (level == null || !level.isClientSide()) return;
        Entity entity = resolveDisplayEntity(blockEntity, level);
        if (entity == null) return; // Unsupported or unavailable modded entity: render the cage only.
        double spin = (level.getGameTime() + partialTick) * 0.025D;
        SpawnerRenderer.renderEntityInSpawner(partialTick, poseStack, bufferSource, packedLight,
                entity, entityRenderer, spin - 0.1D, spin);
    }

    private Entity resolveDisplayEntity(SmartSpawnerBlockEntity blockEntity, Level level) {
        String id = blockEntity.mobId();
        DisplayEntity cached = displayEntities.get(blockEntity);
        if (cached != null && cached.level == level && cached.mobId.equals(id)) return cached.entity;
        try {
            Entity entity = EntityType.byString(id).map(type -> type.create(level)).orElse(null);
            if (entity != null) {
                entity.setPos(blockEntity.getBlockPos().getX() + 0.5,
                        blockEntity.getBlockPos().getY() + 0.5, blockEntity.getBlockPos().getZ() + 0.5);
            }
            displayEntities.put(blockEntity, new DisplayEntity(level, id, entity));
            return entity;
        } catch (RuntimeException unavailableMobRenderer) {
            displayEntities.put(blockEntity, new DisplayEntity(level, id, null));
            return null;
        }
    }

    private record DisplayEntity(Level level, String mobId, Entity entity) { }
}

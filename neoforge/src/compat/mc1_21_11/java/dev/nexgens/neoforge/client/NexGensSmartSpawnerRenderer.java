package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.SmartSpawnerBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;

/** Client-only rotating mob preview. Probe entities are never added to a level. */
public final class NexGensSmartSpawnerRenderer implements BlockEntityRenderer<SmartSpawnerBlockEntity, SpawnerRenderState> {
    private final EntityRenderDispatcher entityRenderer;
    private final Map<SmartSpawnerBlockEntity, DisplayEntity> displayEntities = new WeakHashMap<>();

    public NexGensSmartSpawnerRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.getEntityRenderer();
    }

    @Override
    public SpawnerRenderState createRenderState() { return new SpawnerRenderState(); }

    @Override
    public void extractRenderState(SmartSpawnerBlockEntity blockEntity, SpawnerRenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, crumblingOverlay);
        Level level = blockEntity.getLevel();
        if (level == null || !level.isClientSide()) {
            state.displayEntity = null;
            return;
        }
        Entity entity = resolveDisplayEntity(blockEntity, level);
        try {
            state.displayEntity = entity == null ? null : entityRenderer.extractEntity(entity, partialTick);
        } catch (RuntimeException unavailableMobRenderer) {
            state.displayEntity = null;
        }
        state.spin = (float) ((level.getGameTime() + partialTick) * 0.025D);
        state.scale = 0.35F;
    }

    @Override
    public void submit(SpawnerRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.displayEntity != null) {
            SpawnerRenderer.submitEntityInSpawner(poseStack, collector, state.displayEntity,
                    entityRenderer, state.spin, state.scale, cameraState);
        }
    }

    private Entity resolveDisplayEntity(SmartSpawnerBlockEntity blockEntity, Level level) {
        String id = blockEntity.mobId();
        DisplayEntity cached = displayEntities.get(blockEntity);
        if (cached != null && cached.level == level && cached.mobId.equals(id)) return cached.entity;
        try {
            Entity entity = EntityType.byString(id).map(type -> type.create(level, EntitySpawnReason.COMMAND)).orElse(null);
            if (entity != null) {
                BlockPos pos = blockEntity.getBlockPos();
                entity.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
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

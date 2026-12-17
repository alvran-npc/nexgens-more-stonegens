package dev.nexgens.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nexgens.neoforge.AutoGenBlock;
import dev.nexgens.neoforge.AutoGenBlockEntity;
import dev.nexgens.neoforge.GeneratorHologram;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/** Floating, slowly rotating block above each generator that shows what it produces. */
public final class NexGensGeneratorRenderer
        implements BlockEntityRenderer<AutoGenBlockEntity, NexGensGeneratorRenderer.State> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final ItemModelResolver itemModelResolver;
    private final Map<dev.nexgens.common.AutoGeneratorType, ItemStack> stacks = new EnumMap<>(dev.nexgens.common.AutoGeneratorType.class);

    public NexGensGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    /** Render state: the resolved item model plus animation values. */
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float spin;
        float bob;
        boolean visible;
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(AutoGenBlockEntity blockEntity, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, crumblingOverlay);
        Level level = blockEntity.getLevel();
        state.visible = false;
        if (level == null || !(blockEntity.getBlockState().getBlock() instanceof AutoGenBlock block)) return;
        ItemStack stack = stacks.computeIfAbsent(block.generatorType(),
                type -> new ItemStack(GeneratorHologram.item(type)));
        itemModelResolver.updateForTopItem(state.item, stack, ItemDisplayContext.FIXED, level, null, 0);
        float time = level.getGameTime() + partialTick;
        state.spin = time * 2.0F;
        state.bob = (float) (Math.sin(time * 0.08) * 0.05);
        state.visible = !state.item.isEmpty();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.visible) return;
        poseStack.pushPose();
        poseStack.translate(0.5, 1.42 + state.bob, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spin));
        poseStack.scale(0.55F, 0.55F, 0.55F);
        state.item.submit(poseStack, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}

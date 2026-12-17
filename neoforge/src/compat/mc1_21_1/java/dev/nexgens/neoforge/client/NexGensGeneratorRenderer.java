package dev.nexgens.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nexgens.neoforge.AutoGenBlock;
import dev.nexgens.neoforge.AutoGenBlockEntity;
import dev.nexgens.neoforge.GeneratorHologram;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.Map;

/** Floating, slowly rotating block above each generator that shows what it produces. */
public final class NexGensGeneratorRenderer implements BlockEntityRenderer<AutoGenBlockEntity> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final ItemRenderer itemRenderer;
    private final Map<dev.nexgens.common.AutoGeneratorType, ItemStack> stacks = new EnumMap<>(dev.nexgens.common.AutoGeneratorType.class);

    public NexGensGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(AutoGenBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        if (level == null || !(blockEntity.getBlockState().getBlock() instanceof AutoGenBlock block)) return;
        ItemStack stack = stacks.computeIfAbsent(block.generatorType(),
                type -> new ItemStack(GeneratorHologram.item(type)));
        float time = level.getGameTime() + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.5, 1.42 + Math.sin(time * 0.08) * 0.05, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
        poseStack.scale(0.55F, 0.55F, 0.55F);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, bufferSource, level, 0);
        poseStack.popPose();
    }
}

package dev.nexgens.fabric.client;

import dev.nexgens.fabric.NexGensFabric;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

/** Client-only render setup for the glass generator casings. */
public final class NexGensFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(),
                NexGensFabric.ALL_BLOCKS.toArray(net.minecraft.world.level.block.Block[]::new));
    }
}

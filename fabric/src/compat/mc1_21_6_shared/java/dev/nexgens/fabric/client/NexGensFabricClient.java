package dev.nexgens.fabric.client;

import dev.nexgens.fabric.NexGensFabric;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Block;

/** Client-only render setup for the glass generator casings on Minecraft 1.21.6+. */
public final class NexGensFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.putBlocks(
                ChunkSectionLayer.TRANSLUCENT,
                NexGensFabric.ALL_BLOCKS.toArray(Block[]::new));
    }
}

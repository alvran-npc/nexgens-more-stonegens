package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.NexGensNeoForge;
import dev.nexgens.neoforge.mixin.ItemBlockRenderTypesAccessor;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only render setup for translucent generator casings on Minecraft 1.21.6+. */
@EventBusSubscriber(modid = NexGensNeoForge.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NexGensNeoForgeClient {
    private NexGensNeoForgeClient() { }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> NexGensNeoForge.ALL_BLOCKS.forEach(block ->
                ItemBlockRenderTypesAccessor.nexgens$getTypeByBlock()
                        .put(block.get(), ChunkSectionLayer.TRANSLUCENT)));
    }
}

package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only render setup for the translucent glass casing models. */
@EventBusSubscriber(modid = NexGensNeoForge.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NexGensNeoForgeClient {
    private NexGensNeoForgeClient() { }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> NexGensNeoForge.ALL_BLOCKS.forEach(block ->
                ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.translucent())));
    }
}

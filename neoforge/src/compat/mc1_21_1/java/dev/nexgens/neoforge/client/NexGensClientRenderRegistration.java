package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only renderer registration; this class is never loaded on a dedicated server. */
@EventBusSubscriber(modid = NexGensNeoForge.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NexGensClientRenderRegistration {
    private NexGensClientRenderRegistration() { }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(NexGensNeoForge.SMART_SPAWNER_BE_TYPE.get(),
                NexGensSmartSpawnerRenderer::new);
    }
}

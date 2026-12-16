package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only renderer registration; this class is never loaded on a dedicated server. */
@EventBusSubscriber(modid = NexGensNeoForge.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NexGensClientRenderRegistration {
    private NexGensClientRenderRegistration() { }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(NexGensNeoForge.POWER_CORE_MENU_TYPE.get(), NexGensChestScreen::new);
        event.register(NexGensNeoForge.GENERATOR_DASHBOARD_MENU_TYPE.get(), NexGensChestScreen::new);
        event.register(NexGensNeoForge.GENERATOR_STORAGE_MENU_TYPE.get(), NexGensChestScreen::new);
        event.register(NexGensNeoForge.SMART_SPAWNER_MAIN_MENU_TYPE.get(), NexGensChestScreen::new);
        event.register(NexGensNeoForge.SMART_SPAWNER_STORAGE_MENU_TYPE.get(), NexGensChestScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(NexGensNeoForge.SMART_SPAWNER_BE_TYPE.get(),
                NexGensSmartSpawnerRenderer::new);
    }
}

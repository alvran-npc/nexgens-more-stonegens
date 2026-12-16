package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

/** Shared textured industrial interface for NexGens container menus (Minecraft 1.21.11). */
public final class NexGensChestScreen extends AbstractContainerScreen<ChestMenu> {
    private final Identifier background;

    public NexGensChestScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 114 + menu.getRowCount() * 18;
        this.inventoryLabelY = this.imageHeight - 94;
        this.background = Identifier.fromNamespaceAndPath(NexGensNeoForge.MOD_ID, texturePath(menu, title));
    }

    private static String texturePath(ChestMenu menu, Component title) {
        int rows = menu.getRowCount();
        String text = title.getString().toLowerCase(java.util.Locale.ROOT);
        if (rows == 1) return "textures/gui/power_core.png";
        if (rows == 3) return "textures/gui/smart_spawner_main.png";
        if (rows == 4) return "textures/gui/generator_storage.png";
        if (text.contains("spawner storage")) return "textures/gui/smart_spawner_storage.png";
        return "textures/gui/generator_dashboard.png";
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, this.background, this.leftPos, this.topPos,
                0, 0, this.imageWidth, this.imageHeight, 256, 256);
    }
}

package dev.nexgens.neoforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Matte rectangular button that matches {@link NexGui}. 1.21.11: Button is abstract and renderWidget is final. */
final class FlatButton extends Button {
    boolean highlighted;

    FlatButton(int x, int y, int width, int height, Component label, Button.OnPress onPress) {
        super(x, y, width, height, label, onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    public void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = this.active && isHoveredOrFocused();
        int face = !this.active ? 0xFF272A2F : hover ? 0xFF4A515A : 0xFF3A4048;
        int light = !this.active ? 0xFF30343A : 0xFF5C646E;
        int dark = !this.active ? 0xFF1B1D20 : 0xFF1D2024;
        g.fill(x, y, x + w, y + h, NexGui.EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, face);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, light);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, light);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, dark);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, dark);
        if (highlighted && this.active) g.fill(x + 3, y + h - 3, x + w - 3, y + h - 2, NexGui.AMBER);
        Font font = Minecraft.getInstance().font;
        int color = !this.active ? 0xFF6B7178 : highlighted ? NexGui.AMBER : NexGui.TEXT;
        int textWidth = font.width(getMessage());
        g.drawString(font, getMessage(), x + (w - textWidth) / 2, y + (h - 8) / 2, color, false);
    }
}

package dev.nexgens.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Flat, matte "workshop" look shared by every NexGens screen. Everything is drawn with solid fills
 * (no gradients, glow or glass), so it renders identically on all supported Minecraft versions and
 * needs no GUI textures.
 */
final class NexGui {
    static final int EDGE = 0xFF0E0F11;
    static final int PANEL = 0xFF30343A;
    static final int PANEL_LIGHT = 0xFF444A52;
    static final int PANEL_DARK = 0xFF1F2226;
    static final int WELL = 0xFF181A1D;
    static final int SLOT = 0xFF22252A;
    static final int SLOT_DARK = 0xFF121315;
    static final int SLOT_LIGHT = 0xFF565C65;
    static final int TEXT = 0xFFE7E4DD;
    static final int MUTED = 0xFF9AA1A9;
    static final int AMBER = 0xFFE3A12F;
    static final int GREEN = 0xFF6EBF76;
    static final int RED = 0xFFD9594C;
    static final int STEEL = 0xFF8C949D;

    private NexGui() { }

    /** Window body: dark outline, 1px bevel and small corner bolts. */
    static void window(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, PANEL_LIGHT);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, PANEL_LIGHT);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, PANEL_DARK);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, PANEL_DARK);
        bolt(g, x + 3, y + 3);
        bolt(g, x + w - 6, y + 3);
        bolt(g, x + 3, y + h - 6);
        bolt(g, x + w - 6, y + h - 6);
    }

    private static void bolt(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 3, y + 3, PANEL_DARK);
        g.fill(x, y, x + 2, y + 2, STEEL);
    }

    /** Recessed area for readouts. */
    static void well(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_DARK);
        g.fill(x + 1, y + 1, x + w, y + h, PANEL_LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, WELL);
    }

    /** 18x18 inventory cell; {@code x,y} is the top-left of the cell, not of the item. */
    static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, SLOT_LIGHT);
        g.fill(x, y, x + 17, y + 17, SLOT_DARK);
        g.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
    }

    /** Output cell: same as a slot with an amber base line so take-only storage is recognisable. */
    static void outputSlot(GuiGraphics g, int x, int y) {
        slot(g, x, y);
        g.fill(x + 1, y + 16, x + 17, y + 17, 0xFF8A6A2A);
    }

    /** Coolant cell: slot with a pale blue base line. */
    static void coolantSlot(GuiGraphics g, int x, int y) {
        slot(g, x, y);
        g.fill(x + 1, y + 16, x + 17, y + 17, 0xFF5E94A6);
    }

    static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Segmented meter: 4px cells, colour steps with the fill level. */
    static void meter(GuiGraphics g, int x, int y, int w, int h, double ratio) {
        g.fill(x, y, x + w, y + h, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, WELL);
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        int color = ratio >= 0.85 ? RED : ratio >= 0.55 ? AMBER : GREEN;
        int cells = (w - 2) / 4;
        int lit = (int) Math.ceil(ratio * cells - 1e-9);
        for (int i = 0; i < lit; i++) {
            int cx = x + 1 + i * 4;
            g.fill(cx, y + 1, cx + 3, y + h - 1, color);
        }
    }

    static void led(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 6, y + 6, EDGE);
        g.fill(x + 1, y + 1, x + 5, y + 5, color);
    }

    static void rule(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 1, PANEL_DARK);
        g.fill(x, y + 1, x + w, y + 2, PANEL_LIGHT);
    }
}

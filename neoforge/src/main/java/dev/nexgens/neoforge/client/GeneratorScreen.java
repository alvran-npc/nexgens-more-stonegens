package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.AutoGenBlockEntityCore.GeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

/** Machine screen for every Auto Generator: status, heat, controls and take-only output storage. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private FlatButton modeButton;
    private FlatButton takeAllButton;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = GeneratorMenu.WIDTH;
        this.imageHeight = GeneratorMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(new FlatButton(leftPos + 100, topPos + 19, 66, 13,
                Component.literal("Mode"), b -> press(GeneratorMenu.BUTTON_TOGGLE_MODE)));
        takeAllButton = addRenderableWidget(new FlatButton(leftPos + 114, topPos + 63, 54, 11,
                Component.literal("Take all"), b -> press(GeneratorMenu.BUTTON_TAKE_ALL)));
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean fixed = menu.data(GeneratorMenu.D_SPECIALIZED) == 1;
        modeButton.visible = !fixed;
        modeButton.setMessage(Component.literal(menu.data(GeneratorMenu.D_MODE) == 0 ? "Cobble mode" : "Nether mode"));
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        NexGui.window(g, x, y, imageWidth, imageHeight);

        g.drawString(this.font, this.title, x + 8, y + 6, NexGui.TEXT, false);

        // Readout panel.
        NexGui.well(g, x + 6, y + 16, 164, 46);
        int status = menu.data(GeneratorMenu.D_STATUS);
        int statusColor = switch (status) {
            case 0 -> NexGui.GREEN;
            case 1 -> NexGui.RED;
            case 2 -> NexGui.AMBER;
            default -> NexGui.MUTED;
        };
        String statusText = switch (status) {
            case 0 -> "Running";
            case 1 -> "Overheated " + menu.data(GeneratorMenu.D_COOLDOWN_SECONDS) + "s";
            case 2 -> "Storage full";
            default -> "Disabled";
        };
        NexGui.led(g, x + 10, y + 22, statusColor);
        g.drawString(this.font, statusText, x + 20, y + 21, statusColor, false);
        if (menu.data(GeneratorMenu.D_SPECIALIZED) == 1) {
            g.drawString(this.font, "Fixed output", x + 100, y + 22, NexGui.MUTED, false);
        }

        boolean overheating = menu.data(GeneratorMenu.D_OVERHEAT_ENABLED) == 1;
        double heat = menu.data(GeneratorMenu.D_HEAT_PERMILLE) / 1000.0;
        g.drawString(this.font, "Heat", x + 10, y + 35, NexGui.MUTED, false);
        if (overheating) {
            NexGui.meter(g, x + 34, y + 35, 92, 8, heat);
            g.drawString(this.font, Math.round(heat * 100) + "%", x + 131, y + 35, NexGui.TEXT, false);
        } else {
            g.drawString(this.font, "Overheating off", x + 34, y + 35, NexGui.MUTED, false);
        }

        String cycle = String.format(Locale.ROOT, "%.1f s per output", menu.data(GeneratorMenu.D_INTERVAL_TENTHS) / 10.0);
        g.drawString(this.font, cycle, x + 10, y + 48, NexGui.TEXT, false);
        if (menu.data(GeneratorMenu.D_SPECIALIZED) == 0) {
            String ore = String.format(Locale.ROOT, "Ore %.1f%% (Lv %d)",
                    menu.data(GeneratorMenu.D_CHANCE_TENTHS) / 10.0, menu.data(GeneratorMenu.D_OWNER_LEVEL));
            g.drawString(this.font, ore, x + 166 - this.font.width(ore), y + 48, NexGui.AMBER, false);
        }

        // Storage and inventory.
        g.drawString(this.font, "Output", x + 8, y + 65, NexGui.MUTED, false);
        g.drawString(this.font, "Inventory", x + 8, y + 133, NexGui.MUTED, false);
        NexGui.rule(g, x + 6, y + 138, 164);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i < GeneratorMenu.STORAGE_SLOTS) NexGui.outputSlot(g, x + slot.x - 1, y + slot.y - 1);
            else NexGui.slot(g, x + slot.x - 1, y + slot.y - 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Labels are drawn in renderBg.
    }
}

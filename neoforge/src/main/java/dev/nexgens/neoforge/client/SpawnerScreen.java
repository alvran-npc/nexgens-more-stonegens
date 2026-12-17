package dev.nexgens.neoforge.client;

import dev.nexgens.neoforge.SmartSpawnerBlockEntityCore.SpawnerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

/** Smart Spawner screen: stats, paged loot storage, filter toggle and experience collection. */
public final class SpawnerScreen extends AbstractContainerScreen<SpawnerMenu> {
    private FlatButton previous;
    private FlatButton next;
    private FlatButton takePage;
    private FlatButton sort;
    private FlatButton filter;
    private FlatButton collect;

    public SpawnerScreen(SpawnerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = SpawnerMenu.WIDTH;
        this.imageHeight = SpawnerMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        previous = addRenderableWidget(new FlatButton(leftPos + 8, topPos + 56, 14, 12, Component.literal("<"),
                b -> press(SpawnerMenu.BUTTON_PREVIOUS)));
        next = addRenderableWidget(new FlatButton(leftPos + 24, topPos + 56, 14, 12, Component.literal(">"),
                b -> press(SpawnerMenu.BUTTON_NEXT)));
        takePage = addRenderableWidget(new FlatButton(leftPos + 82, topPos + 56, 28, 12, Component.literal("Take"),
                b -> press(SpawnerMenu.BUTTON_TAKE_PAGE)));
        sort = addRenderableWidget(new FlatButton(leftPos + 112, topPos + 56, 26, 12, Component.literal("Sort"),
                b -> press(SpawnerMenu.BUTTON_SORT)));
        filter = addRenderableWidget(new FlatButton(leftPos + 140, topPos + 56, 30, 12, Component.literal("Filter"),
                b -> press(SpawnerMenu.BUTTON_FILTER)));
        collect = addRenderableWidget(new FlatButton(leftPos + 118, topPos + 40, 48, 11, Component.literal("Collect"),
                b -> press(SpawnerMenu.BUTTON_CLAIM_XP)));
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int page = menu.data(SpawnerMenu.D_PAGE);
        int pages = Math.max(1, menu.data(SpawnerMenu.D_PAGES));
        previous.active = page > 0;
        next.active = page + 1 < pages;
        filter.highlighted = menu.filterOn();
        takePage.active = !menu.filterOn();
        collect.active = menu.storedExperience() > 0;
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /** In filter mode a click on a stored item toggles it on the allow list instead of picking it up. */
    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        if (slot != null && menu.filterOn() && slot.index < SpawnerMenu.PAGE_SLOTS) {
            if (slot.hasItem()) press(SpawnerMenu.BUTTON_FILTER_SLOT_BASE + slot.index);
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        NexGui.window(g, x, y, imageWidth, imageHeight);
        g.drawString(this.font, this.title, x + 8, y + 6, NexGui.TEXT, false);

        NexGui.well(g, x + 6, y + 16, 164, 36);
        String stack = "Stack x" + menu.data(SpawnerMenu.D_STACK);
        g.drawString(this.font, stack, x + 10, y + 20, NexGui.AMBER, false);
        String kills = menu.data(SpawnerMenu.D_MIN_KILLS) + "-" + menu.data(SpawnerMenu.D_MAX_KILLS)
                + " kills / " + menu.data(SpawnerMenu.D_CYCLE_SECONDS) + " s";
        g.drawString(this.font, kills, x + 166 - this.font.width(kills), y + 20, NexGui.TEXT, false);

        int used = menu.data(SpawnerMenu.D_USED);
        int capacity = Math.max(1, menu.data(SpawnerMenu.D_CAPACITY));
        NexGui.meter(g, x + 10, y + 31, 96, 7, used / (double) capacity);
        g.drawString(this.font, used + "/" + capacity + " slots", x + 110, y + 31, NexGui.MUTED, false);
        g.drawString(this.font, "XP " + menu.storedExperience(), x + 10, y + 42, NexGui.GREEN, false);

        int page = menu.data(SpawnerMenu.D_PAGE) + 1;
        int pages = Math.max(1, menu.data(SpawnerMenu.D_PAGES));
        g.drawString(this.font, page + "/" + pages, x + 44, y + 58, NexGui.TEXT, false);

        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            if (i < SpawnerMenu.PAGE_SLOTS) {
                NexGui.outputSlot(g, sx, sy);
                if (menu.filterOn() && slot.hasItem()) {
                    NexGui.outline(g, sx, sy, 18, 18, menu.isAllowed(i) ? NexGui.GREEN : 0xFF6B3A35);
                }
            } else {
                NexGui.slot(g, sx, sy);
            }
        }

        NexGui.rule(g, x + 6, y + 164, 164);
        if (menu.filterOn()) {
            String hint = menu.data(SpawnerMenu.D_ALLOWED_COUNT) == 0
                    ? "Filter ON - nothing allowed yet" : "Filter ON - click items to allow";
            g.drawString(this.font, hint, x + 8, y + 167, NexGui.AMBER, false);
        } else {
            g.drawString(this.font, "Inventory", x + 8, y + 167, NexGui.MUTED, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Labels are drawn in renderBg.
    }
}

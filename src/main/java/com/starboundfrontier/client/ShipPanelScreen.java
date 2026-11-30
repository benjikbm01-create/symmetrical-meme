package com.starboundfrontier.client;

import com.starboundfrontier.ship.ShipPanelMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ship panel: fuel/oxygen service slots, power and life-support readout, cargo hold, minor repair. */
public class ShipPanelScreen extends AbstractContainerScreen<ShipPanelMenu> {

    public ShipPanelScreen(ShipPanelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = ShipPanelMenu.cargoTop() + menu.cargoRows() * 18 + 14 + 76 + 6;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.shipyard.repair"),
            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0)).bounds(leftPos + 122, topPos + 53, 48, 14).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.panel(g, x, y, imageWidth, imageHeight);
        UiTheme.header(g, font, x + 1, y + 1, imageWidth - 2, title);
        bar(g, x + 52, y + 18, "Fuel", menu.data(0) * 10L, menu.data(1) * 10L, 0xFFF2B33D);
        bar(g, x + 52, y + 30, "Power", menu.data(2) * 100L, menu.data(3) * 100L, 0xFF3FA34D);
        bar(g, x + 52, y + 42, "O2", menu.data(4) * 10L, menu.data(5) * 10L, 0xFF4FD1E8);
        boolean ls = (menu.data(6) & ShipPanelMenu.FLAG_LIFE_SUPPORT) != 0;
        g.drawString(font, Component.translatable(ls ? "screen.starbound_frontier.panel.ls_on" : "screen.starbound_frontier.panel.ls_off"),
            x + 52, y + 56, ls ? UiTheme.GO : UiTheme.NO_GO, false);
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, UiTheme.BEZEL_DARK);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, UiTheme.INSET);
        }
    }

    private void bar(GuiGraphics g, int x, int y, String label, long value, long cap, int color) {
        g.drawString(font, label, x, y, UiTheme.TEXT_DIM, false);
        UiTheme.gauge(g, x + 30, y, 60, 7, cap <= 0 ? 0 : value / (double) cap, 0, 0, color, 0);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

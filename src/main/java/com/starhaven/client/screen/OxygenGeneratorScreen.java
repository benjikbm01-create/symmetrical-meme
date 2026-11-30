package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.machine.OxygenGeneratorMenu;
import com.starhaven.survival.Oxygen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class OxygenGeneratorScreen extends AbstractContainerScreen<OxygenGeneratorMenu> {

    public OxygenGeneratorScreen(OxygenGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 190;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth, title);
        UiTheme.display(g, x + 6, y + 20, imageWidth - 12, 80);
        for (Slot s : menu.slots) UiTheme.slot(g, x + s.x, y + s.y);
        g.drawString(font, Component.translatable("screen.starhaven.oxygen.tank"), x + 12, y + 30, UiTheme.TEXT_DIM, false);
        OxygenGeneratorBlockEntity.Status status = OxygenGeneratorBlockEntity.Status.values()[Math.max(0, Math.min(4, menu.data(0)))];
        int air = menu.data(1), cap = menu.data(2);
        if (cap > 0) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("screen.starhaven.oxygen.habitat", air, cap).getString(), 112), x + 52, y + 30, UiTheme.CYAN, false);
            UiTheme.bar(g, x + 52, y + 42, 112, 8, air / (double) cap, 0xFF5BC8F5);
        } else {
            g.drawString(font, Component.translatable("screen.starhaven.oxygen.outdoors"), x + 52, y + 30, UiTheme.TEXT_DIM, false);
        }
        if (Oxygen.capacity(menu.tank()) > 0) {
            UiTheme.bar(g, x + 52, y + 54, 112, 5, Oxygen.stored(menu.tank()) / (double) Oxygen.capacity(menu.tank()), 0xFF8FE3FF);
        }
        Component text = Component.translatable("status.starhaven.oxygen." + status.name().toLowerCase());
        UiTheme.paragraph(g, font, text, x + 12, y + 66, imageWidth - 24,
            status == OxygenGeneratorBlockEntity.Status.RUNNING || status == OxygenGeneratorBlockEntity.Status.FULL ? UiTheme.GO : UiTheme.ORANGE);
        g.drawString(font, Component.translatable("screen.starhaven.grid_short", menu.data(3), menu.data(4)), x + 12, y + 88, UiTheme.TEXT_DIM, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

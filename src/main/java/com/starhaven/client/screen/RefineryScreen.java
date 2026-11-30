package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.RefineryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class RefineryScreen extends AbstractContainerScreen<RefineryMenu> {

    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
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
        g.drawString(font, Component.translatable("screen.starhaven.refinery.in"), x + 34, y + 30, UiTheme.TEXT_DIM, false);
        g.drawString(font, Component.translatable("screen.starhaven.refinery.out"), x + 108, y + 30, UiTheme.TEXT_DIM, false);
        int progress = menu.data(0), total = Math.max(1, menu.data(1));
        UiTheme.bar(g, x + 66, y + 48, 44, 8, progress / (double) total, UiTheme.ORANGE);
        int buffer = menu.data(3);
        UiTheme.bar(g, x + 66, y + 60, 44, 4, buffer / (double) FuelRefineryBlockEntity.FUEL_PER_CANISTER, 0xFFF2C53D);
        FuelRefineryBlockEntity.Status status = FuelRefineryBlockEntity.Status.values()[Math.max(0, Math.min(4, menu.data(2)))];
        Component text = Component.translatable("status.starhaven.refinery." + status.name().toLowerCase());
        g.drawString(font, UiTheme.fit(font, text.getString(), imageWidth - 24), x + 12, y + 70,
            status == FuelRefineryBlockEntity.Status.WORKING ? UiTheme.GO : UiTheme.ORANGE, false);
        g.drawString(font, Component.translatable("screen.starhaven.grid_short", menu.data(4), menu.data(5)), x + 12, y + 82, UiTheme.TEXT_DIM, false);
        g.drawString(font, UiTheme.fit(font, Component.translatable("screen.starhaven.refinery.help").getString(), imageWidth - 24), x + 12, y + 91, UiTheme.TEXT_DIM, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

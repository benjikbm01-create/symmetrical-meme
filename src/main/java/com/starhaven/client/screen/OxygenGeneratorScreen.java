package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.machine.OxygenGeneratorMenu;
import com.starhaven.survival.Oxygen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Oxygen Generator: water in, power in, oxygen out — every input and the reason it stops are on screen. */
public class OxygenGeneratorScreen extends AbstractContainerScreen<OxygenGeneratorMenu> {

    private Button toggle;

    public OxygenGeneratorScreen(OxygenGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 190;
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OxygenGeneratorMenu.BUTTON_TOGGLE);
        }).bounds(leftPos + imageWidth - 52, topPos + 4, 46, 12).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (toggle != null) toggle.setMessage(Component.translatable(menu.data(11) == 1 ? "screen.starhaven.oxygen.on" : "screen.starhaven.oxygen.off"));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth - 50, title);
        UiTheme.display(g, x + 6, y + 18, imageWidth - 12, 84);
        for (Slot s : menu.slots) UiTheme.slot(g, x + s.x, y + s.y);
        OxygenGeneratorBlockEntity.Status status = OxygenGeneratorBlockEntity.Status.values()[Math.max(0, Math.min(4, menu.data(0)))];
        boolean intake = menu.data(10) == 1;
        int bx = x + 40, bw = 124;
        // water (or air intake)
        g.drawString(font, Component.translatable("screen.starhaven.oxygen.water_label"), x + 12, y + 21, UiTheme.TEXT_DIM, false);
        if (intake) {
            UiTheme.paragraph(g, font, Component.translatable("screen.starhaven.oxygen.intake"), bx, y + 22, bw, UiTheme.CYAN);
        } else {
            g.drawString(font, Component.translatable("screen.starhaven.oxygen.water", menu.data(1), menu.data(2)), bx, y + 22, UiTheme.TEXT, false);
            UiTheme.bar(g, bx, y + 32, bw, 5, menu.data(1) / (double) Math.max(1, menu.data(2)), 0xFF4FA8E0);
        }
        // buffer and rate
        int buffer = menu.data(3), bufCap = menu.data(4), rate = menu.data(5);
        g.drawString(font, UiTheme.fit(font, Component.translatable("screen.starhaven.oxygen.buffer", buffer, bufCap, rate).getString(), bw), bx, y + 41, UiTheme.TEXT, false);
        UiTheme.bar(g, bx, y + 51, bw, 5, buffer / (double) Math.max(1, bufCap), 0xFF5BC8F5);
        // network storage
        int net = menu.wide(6), netCap = menu.wide(8);
        Component netLine = netCap > bufCap
            ? Component.translatable("screen.starhaven.oxygen.network", String.format("%,d", net), String.format("%,d", netCap))
            : Component.translatable("screen.starhaven.oxygen.no_network");
        g.drawString(font, UiTheme.fit(font, netLine.getString(), bw), bx, y + 59, netCap > bufCap ? UiTheme.CYAN : UiTheme.TEXT_DIM, false);
        // tank being filled
        g.drawString(font, Component.translatable("screen.starhaven.oxygen.tank"), x + 12, y + 65, UiTheme.TEXT_DIM, false);
        if (Oxygen.capacity(menu.tank()) > 0) {
            UiTheme.bar(g, x + 12, y + 92, 26, 3, Oxygen.stored(menu.tank()) / (double) Oxygen.capacity(menu.tank()), 0xFF8FE3FF);
        }
        // status and power
        Component text = Component.translatable("status.starhaven.oxygen." + status.name().toLowerCase());
        UiTheme.paragraph(g, font, text, bx, y + 70, bw,
            status == OxygenGeneratorBlockEntity.Status.RUNNING || status == OxygenGeneratorBlockEntity.Status.FULL ? UiTheme.GO : UiTheme.ORANGE);
        g.drawString(font, UiTheme.fit(font, Component.translatable("screen.starhaven.oxygen.power", menu.data(14), menu.data(12), menu.data(13)).getString(), bw),
            bx, y + 91, UiTheme.TEXT_DIM, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

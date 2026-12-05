package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** A plating seam: a 2 px groove across the panel between sections. */
public class Seam extends UiNode {

    @Override
    protected int prefH(Ui ui, int width) {
        return 2;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(x, y, x + w, y + 1, 0xFFCDD5DB);
        g.fill(x, y + 1, x + w, y + 2, UiColors.PANEL_HI);
    }
}

package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A picture drawn by the screen (a process diagram, a map) in the box the layout gives it. Text on it goes through
 * {@link Ui#text}, so it is fitted and checked like any other text.
 */
public class Paint extends UiNode {

    @FunctionalInterface
    public interface Painter {
        void paint(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, float partialTick);
    }

    private final Painter painter;
    private final int prefW, prefH;
    @Nullable private Supplier<Component> says;

    public Paint(int prefW, int prefH, Painter painter) {
        this.prefW = prefW;
        this.prefH = prefH;
        this.painter = painter;
    }

    public Paint says(Supplier<Component> narration) {
        this.says = narration;
        return this;
    }

    @Override
    protected int prefW(Ui ui) {
        return prefW;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return prefH;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (w > 0 && h > 0) painter.paint(ui, g, x, y, w, h, mouseX, mouseY, partialTick);
    }

    @Nullable
    @Override
    public Component narration() {
        return says == null ? null : says.get();
    }
}

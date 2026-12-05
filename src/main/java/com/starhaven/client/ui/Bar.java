package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A segmented gauge bar on a dark track: the fill with a lit top edge, segment gaps every ~16 px, and an optional white
 * marker (e.g. "fuel left after this trip"). The number it shows is always written next to it by the screen.
 */
public class Bar extends UiNode {

    private final Supplier<Double> fill;
    private final Supplier<Integer> colour;
    @Nullable private Supplier<Double> marker;
    @Nullable private Supplier<Integer> markerColour;
    @Nullable private Supplier<Component> says;
    private boolean segmented = true;

    public Bar(Supplier<Double> fill, Supplier<Integer> colour) {
        this.fill = fill;
        this.colour = colour;
    }

    public Bar marker(Supplier<Double> at, Supplier<Integer> colour) {
        this.marker = at;
        this.markerColour = colour;
        return this;
    }

    public Bar says(Supplier<Component> narration) {
        this.says = narration;
        return this;
    }

    public Bar smooth() {
        this.segmented = false;
        return this;
    }

    @Override
    protected int prefW(Ui ui) {
        return 40;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 9;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int bh = Math.min(h, 9), by = y + (h - bh) / 2;
        g.fill(x, by, x + w, by + bh, UiColors.DISPLAY_EDGE);
        g.fill(x + 1, by + 1, x + w - 1, by + bh - 1, UiColors.BAR_EMPTY);
        double f = Mth.clamp(fill.get() == null ? 0 : fill.get(), 0, 1);
        int fx = x + 1 + (int) Math.round((w - 2) * f);
        int c = colour.get();
        if (fx > x + 1) {
            g.fill(x + 1, by + 1, fx, by + bh - 1, c);
            g.fill(x + 1, by + 1, fx, by + 2, UiColors.mix(c, 0xFFFFFFFF, 0.3f));
            g.fill(x + 1, by + bh - 2, fx, by + bh - 1, UiColors.mix(c, 0xFF000000, 0.25f));
        }
        if (segmented && w > 24) {
            int segs = Math.max(2, Math.min(12, (w - 2) / 16));
            for (int i = 1; i < segs; i++) {
                int sx = x + 1 + (w - 2) * i / segs;
                g.fill(sx, by + 1, sx + 1, by + bh - 1, UiColors.DISPLAY_EDGE);
            }
        }
        if (marker != null && marker.get() != null) {
            int mx = x + 1 + (int) Math.round((w - 3) * Mth.clamp(marker.get(), 0, 1));
            g.fill(mx, y, mx + 1, y + h, markerColour == null ? 0xFFFFFFFF : markerColour.get());
        }
    }

    @Nullable
    @Override
    public Component narration() {
        return says == null ? null : says.get();
    }
}

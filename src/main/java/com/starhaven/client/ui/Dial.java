package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A round gauge: a 270° scale of ticks (teal, the top quarter green), a needle at the value, a hub. Sized from its box;
 * its reading and caption are separate {@link Text}s so they are fitted and checked like all text.
 */
public class Dial extends UiNode {

    private final Supplier<Double> value;
    @Nullable private Supplier<Component> says;

    public Dial(Supplier<Double> value) {
        this.value = value;
    }

    public Dial says(Supplier<Component> narration) {
        this.says = narration;
        return this;
    }

    @Override
    protected int prefW(Ui ui) {
        return 40;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 40;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int r = Math.min(40, Math.min(w, h) / 2 - 1);
        if (r < 6) return;
        int cx = x + w / 2, cy = y + h / 2;
        disc(g, cx, cy, r, UiColors.PANEL_SH);
        disc(g, cx, cy, r - 1, 0xFF0A141E);
        int ticks = Math.max(9, Math.min(19, r / 2));
        for (int i = 0; i < ticks; i++) {
            double t = i / (double) (ticks - 1);
            double a = Math.toRadians(135 + 270 * t);
            int c = t > 0.66 ? UiColors.GO : UiColors.TEAL;
            for (int k = r - 5; k <= r - 3; k++) {
                int px = cx + (int) Math.round(Math.cos(a) * k), py = cy + (int) Math.round(Math.sin(a) * k);
                g.fill(px, py, px + 1, py + 1, c);
            }
        }
        double v = Mth.clamp(value.get() == null ? 0 : value.get(), 0, 1);
        double a = Math.toRadians(135 + 270 * v);
        for (int k = 0; k <= r - 7; k++) {
            int px = cx + (int) Math.round(Math.cos(a) * k), py = cy + (int) Math.round(Math.sin(a) * k);
            g.fill(px, py, px + 1, py + 1, UiColors.ORANGE);
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFF0F6FA);
    }

    public static void disc(GuiGraphics g, int cx, int cy, int r, int colour) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.floor(Math.sqrt(r * r - dy * dy + 0.25));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, colour);
        }
    }

    @Nullable
    @Override
    public Component narration() {
        return says == null ? null : says.get();
    }
}

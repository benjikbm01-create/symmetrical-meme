package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/**
 * A status chip: icon + word on a tinted dark plate ("✓ RUNNING", "✗ NO POWER"). Never colour alone: the icon and the
 * word carry the meaning, the colour only repeats it.
 */
public class Chip extends UiNode {

    private final Supplier<Component> word;
    private final Supplier<String> icon;
    private final Supplier<UiColors.Tone> tone;

    public Chip(Supplier<Component> word, Supplier<String> icon, Supplier<UiColors.Tone> tone) {
        this.word = word;
        this.icon = icon;
        this.tone = tone;
    }

    @Override
    protected int prefW(Ui ui) {
        return 3 + 8 + 3 + ui.font.width(word.get()) + 4;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 12;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        UiColors.Tone t = tone.get();
        int fill = t.fill();
        g.fill(x, y, x + w, y + h, UiColors.mix(UiColors.DISPLAY, fill, 0.16f));
        g.fill(x, y, x + 2, y + h, fill);
        TextAudit.box(x, y, w, h);
        Ui.icon(g, icon.get(), x + 4, y + (h - 8) / 2, fill);
        Text.draw(ui, g, word.get(), x + 14, y + (h - Ui.LINE) / 2, Math.max(0, w - 16), Ui.LINE, t.on(UiColors.Surface.DARK), false,
            1, Text.HAlign.START, hovered, mouseX, mouseY);
    }

    @Override
    public Component narration() {
        return word.get();
    }
}

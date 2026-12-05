package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** An 8x8 pixel-art icon (white sprite tinted in game), centred in its box. Optional narration for meaning-bearing icons. */
public class Icon extends UiNode {

    private final Supplier<String> name;
    private final Supplier<Integer> colour;
    @Nullable private Supplier<Component> says;

    public Icon(Supplier<String> name, Supplier<Integer> colour) {
        this.name = name;
        this.colour = colour;
    }

    public static Icon of(String name, int colour) {
        return new Icon(() -> name, () -> colour);
    }

    public Icon says(Supplier<Component> narration) {
        this.says = narration;
        return this;
    }

    @Override
    protected int prefW(Ui ui) {
        return 8;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return Ui.LINE;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        String n = name.get();
        if (n != null) Ui.icon(g, n, x + (w - 8) / 2, y + (h - 8) / 2, colour.get());
    }

    @Nullable
    @Override
    public Component narration() {
        return says == null ? null : says.get();
    }
}

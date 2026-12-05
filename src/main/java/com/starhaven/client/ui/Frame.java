package com.starhaven.client.ui;

import com.starhaven.Starhaven;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A textured box around one child: the screen's bevelled white plating (with screws), a plain plate, a recessed inset,
 * a dark display with faint scanlines (optionally gridded), or the title strip. It sets the surface its descendants'
 * text is drawn on, so their colours stay readable. Nine-slice sprites from {@code tools/art/generate_gui.py}.
 */
public class Frame extends UiNode {

    public enum Style {
        PANEL("ui/panel", UiColors.Surface.LIGHT, 8),
        PLATE("ui/plate", UiColors.Surface.LIGHT, 4),
        INSET("ui/inset", UiColors.Surface.LIGHT, 3),
        DISPLAY("ui/display", UiColors.Surface.DARK, 4),
        GRID("ui/display_grid", UiColors.Surface.DARK, 4),
        TITLE("ui/title_strip", UiColors.Surface.TITLE, 3),
        NONE(null, null, 0);

        @Nullable final ResourceLocation sprite;
        @Nullable final UiColors.Surface surface;
        final int pad;

        Style(@Nullable String sprite, @Nullable UiColors.Surface surface, int pad) {
            this.sprite = sprite == null ? null : Starhaven.id(sprite);
            this.surface = surface;
            this.pad = pad;
        }
    }

    private final Style style;
    private final UiNode child;
    private int padX, padY;

    public Frame(Style style, UiNode child) {
        this.style = style;
        this.child = child;
        this.padX = style.pad;
        this.padY = style.pad;
    }

    public Frame pad(int p) {
        this.padX = p;
        this.padY = p;
        return this;
    }

    public Frame pad(int px, int py) {
        this.padX = px;
        this.padY = py;
        return this;
    }

    public Style style() {
        return style;
    }

    @Override
    public List<UiNode> kids() {
        return List.of(child);
    }

    @Override
    protected int prefW(Ui ui) {
        return child.measureW(ui) + 2 * padX;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return child.measureH(ui, Math.max(0, width - 2 * padX)) + 2 * padY;
    }

    @Override
    protected void arrange(Ui ui) {
        UiColors.Surface s = style.surface != null ? style.surface : surface;
        if (style.surface != null) surface = s;
        child.layout(ui, x + padX, y + padY, w - 2 * padX, h - 2 * padY, s);
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (style.sprite != null && w > 0 && h > 0) {
            g.blitSprite(style.sprite, x, y, w, h);
            if (UiColors.highContrast() && w > 4 && h > 4) {
                // high contrast: plain near-black displays (no grid or scanlines behind the text), whiter plating
                if (style.surface == UiColors.Surface.DARK) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xF0020406);
                else if (style.surface == UiColors.Surface.LIGHT) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xB0FFFFFF);
            }
            TextAudit.box(x, y, w, h);
        }
    }
}

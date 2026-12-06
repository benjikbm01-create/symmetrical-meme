package com.starhaven.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Text in a box: the only way Stage 7 screens draw words. The box comes from the layout; the text is fitted into it in
 * the order of docs/STAGE7_GUI.md: (a) wrap onto more lines while the box has room (the layout grows the box for
 * wrapping text), (b) the translation's short variant ({@code <key>.short}) if it has one, (c) only then cut with "…"
 * and show the whole text as a tooltip on hover. Never clipped mid-glyph, never past the box, never below the vanilla
 * font size; the colour follows the {@link UiColors.Tone} and the surface (AA contrast).
 */
public class Text extends UiNode {

    public enum HAlign { START, CENTER, END }

    private final Supplier<Component> text;
    private UiColors.Tone tone = UiColors.Tone.NORMAL;
    @Nullable private Supplier<UiColors.Tone> toneSupplier;
    private int maxLines = 1;
    private HAlign halign = HAlign.START;
    @Nullable private String reserve;
    @Nullable private Boolean shadow;

    public Text(Supplier<Component> text) {
        this.text = text;
    }

    public static Text of(Component c) {
        return new Text(() -> c);
    }

    public static Text of(Supplier<Component> c) {
        return new Text(c);
    }

    public Text tone(UiColors.Tone t) {
        this.tone = t;
        return this;
    }

    public Text tone(Supplier<UiColors.Tone> t) {
        this.toneSupplier = t;
        return this;
    }

    /** Wraps onto as many lines as it needs (the layout makes the box tall enough where it can). */
    public Text wrap() {
        this.maxLines = Integer.MAX_VALUE;
        return this;
    }

    public Text lines(int max) {
        this.maxLines = Math.max(1, max);
        return this;
    }

    public Text center() {
        this.halign = HAlign.CENTER;
        return this;
    }

    public Text end() {
        this.halign = HAlign.END;
        return this;
    }

    /** Keeps at least the width of this sample (e.g. "9,999 / 9,999") so changing numbers do not shift the layout. */
    public Text reserve(String sample) {
        this.reserve = sample;
        return this;
    }

    public Text shadow(boolean s) {
        this.shadow = s;
        return this;
    }

    public Component current() {
        Component c = text.get();
        return c == null ? Component.empty() : c;
    }

    private boolean shadowed() {
        return shadow != null ? shadow : surface == UiColors.Surface.DARK;
    }

    @Override
    protected int prefW(Ui ui) {
        int s = shadowed() ? 1 : 0;
        int wdt = ui.font.width(current());
        if (reserve != null) wdt = Math.max(wdt, ui.font.width(reserve));
        if (maxLines > 1) wdt = Math.min(wdt, 220);   // wrapping text does not ask for a whole screen line
        return wdt + s;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        if (maxLines <= 1) return Ui.LINE;
        int n = ui.font.split(current(), Math.max(1, width - (shadowed() ? 1 : 0))).size();
        return Math.max(1, Math.min(maxLines, n)) * Ui.LINE;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        UiColors.Tone t = toneSupplier != null ? toneSupplier.get() : tone;
        draw(ui, g, current(), x, y, w, h, t.on(surface), shadowed(), maxLines, halign, hovered, mouseX, mouseY);
    }

    @Override
    public Component narration() {
        return current();
    }

    // ------------------------------------------------------------------ fitting (also used for text on maps and pictures)

    /** The result of fitting a text into a box: the lines to draw, and whether the full text must be offered as a tooltip. */
    public record Fitted(List<FormattedCharSequence> lines, boolean truncated, boolean shortened) {}

    /** The {@code <key>.short} variant of a translated text, with the same arguments, if the language has one. */
    @Nullable
    public static Component shortVariant(Component full) {
        if (full.getContents() instanceof TranslatableContents tc) {
            String key = tc.getKey() + ".short";
            if (Language.getInstance().has(key)) return Component.translatable(key, tc.getArgs()).withStyle(full.getStyle());
        }
        return null;
    }

    public static Fitted fit(Font font, Component full, int width, int height, int maxLines) {
        int avail = Math.max(1, Math.min(maxLines, height / Ui.LINE));
        if (height >= 9 && height < Ui.LINE) avail = 1;
        List<FormattedCharSequence> lines = font.split(full, Math.max(1, width));
        if (lines.size() <= avail && widest(font, lines) <= width) return new Fitted(lines, false, false);
        Component shorter = shortVariant(full);
        if (shorter != null) {
            List<FormattedCharSequence> sl = font.split(shorter, Math.max(1, width));
            if (sl.size() <= avail && widest(font, sl) <= width) return new Fitted(sl, false, true);
        }
        Component src = shorter != null ? shorter : full;
        List<FormattedText> parts = font.getSplitter().splitLines(src, Math.max(1, width), Style.EMPTY);
        List<FormattedCharSequence> out = new ArrayList<>();
        for (int i = 0; i < avail - 1 && i < parts.size(); i++) out.add(Language.getInstance().getVisualOrder(parts.get(i)));
        // the last line: the rest of the text, cut to the width with an ellipsis
        List<FormattedText> rest = new ArrayList<>();
        for (int i = Math.min(avail - 1, parts.size()); i < parts.size(); i++) {
            if (!rest.isEmpty()) rest.add(FormattedText.of(" "));
            rest.add(parts.get(i));
        }
        int ell = font.width("…");
        FormattedText head = font.substrByWidth(FormattedText.composite(rest), Math.max(0, width - ell));
        String headString = head.getString().stripTrailing();
        FormattedText cut = headString.length() < head.getString().length()
            ? font.substrByWidth(head, font.width(headString)) : head;
        out.add(Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("…", src.getStyle()))));
        return new Fitted(out, true, shorter != null);
    }

    private static int widest(Font font, List<FormattedCharSequence> lines) {
        int m = 0;
        for (FormattedCharSequence l : lines) m = Math.max(m, font.width(l));
        return m;
    }

    /**
     * Draws {@code full} fitted into the box (x, y, w, h), records every line for the text check, and offers the whole
     * text as a tooltip when it had to be shortened and the mouse is over the box.
     */
    public static void draw(Ui ui, GuiGraphics g, Component full, int x, int y, int w, int h, int colour, boolean shadow,
                            int maxLines, HAlign halign, boolean hovered, int mouseX, int mouseY) {
        Font font = ui.font;
        int inner = w - (shadow ? 1 : 0);
        if (inner <= 0 || full.getString().isEmpty()) return;
        Fitted f = fit(font, full, inner, h, maxLines);
        int total = f.lines().size() * Ui.LINE;
        int ty = y + Math.max(0, (h - total) / 2) + (h >= Ui.LINE ? 1 : 0);
        boolean tip = f.truncated() || f.shortened();
        int[] box = {x, y, x + w, y + h};
        TextAudit.framework(true);
        try {
            for (FormattedCharSequence line : f.lines()) {
                int lw = font.width(line);
                int lx = switch (halign) {
                    case CENTER -> x + Math.max(0, (inner - lw + 1) / 2);
                    case END -> x + Math.max(0, inner - lw + 1);
                    default -> x;
                };
                g.drawString(font, line, lx, ty, colour, shadow);
                TextAudit.fitted(plain(line), lw, lx, ty, colour, shadow, g.pose().last().pose(), box, f.truncated(), tip);
                ty += Ui.LINE;
            }
        } finally {
            TextAudit.framework(false);
        }
        if (tip && hovered) ui.tooltip(full, mouseX, mouseY);
    }

    /** One line that was already wrapped to {@code w} (scrolling text): drawn and recorded with its line box. */
    public static void drawLine(Ui ui, GuiGraphics g, FormattedCharSequence line, int x, int y, int w, int colour, boolean shadow) {
        int lw = ui.font.width(line);
        TextAudit.framework(true);
        try {
            g.drawString(ui.font, line, x, y + 1, colour, shadow);
            TextAudit.fitted(plain(line), lw, x, y + 1, colour, shadow, g.pose().last().pose(), new int[]{x, y, x + w + (shadow ? 1 : 0), y + Ui.LINE},
                false, false);
        } finally {
            TextAudit.framework(false);
        }
    }

    public static String plain(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((i, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
        });
        return sb.toString();
    }
}

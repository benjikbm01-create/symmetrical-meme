package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Long text that scrolls by whole lines (the handbook, an engine's data sheet, a room's notes): the paragraphs are
 * wrapped to the box's width, only lines that fit whole are drawn, and a scroll bar with arrows shows when there is
 * more. Mouse wheel anywhere over it; Up/Down/Page Up/Page Down/Home/End when focused. Each paragraph has a tone, or a
 * colour from elsewhere (the server's) that is made readable on the surface first ({@link UiColors#readable}).
 */
public class TextView extends UiNode {

    /** One paragraph: text, and either a tone or an explicit colour (0 = use the tone). */
    public record Para(Component text, UiColors.Tone tone, int colour, int gapBefore) {
        public static Para of(Component text, UiColors.Tone tone) {
            return new Para(text, tone, 0, 0);
        }

        public static Para coloured(Component text, int colour) {
            return new Para(text, UiColors.Tone.NORMAL, colour, 0);
        }

        public Para gap(int px) {
            return new Para(text, tone, colour, px);
        }
    }

    private record Line(FormattedCharSequence text, int colour, int y) {}

    private final Supplier<List<Para>> paras;
    private int first;
    private List<Line> lines = List.of();
    private int cachedW = -1;
    private String cachedKey = "";
    private int prefLines = 6;

    public TextView(Supplier<List<Para>> paras) {
        this.paras = paras;
    }

    public static TextView of(Supplier<Component> text, UiColors.Tone tone) {
        return new TextView(() -> List.of(Para.of(text.get(), tone)));
    }

    /** How many lines it asks for before growing (it still shows fewer when the layout gives it less). */
    public TextView rows(int n) {
        this.prefLines = n;
        return this;
    }

    private List<Line> wrap(Ui ui, int width) {
        List<Para> ps = paras.get();
        StringBuilder key = new StringBuilder();
        for (Para p : ps) key.append(p.text().getString()).append('\u0001').append(p.tone()).append(p.colour()).append(p.gapBefore());
        key.append(UiColors.highContrast()).append(UiColors.colourBlind()).append(surface);
        if (width == cachedW && key.toString().equals(cachedKey)) return lines;
        List<Line> out = new ArrayList<>();
        int y = 0;
        for (Para p : ps) {
            if (!out.isEmpty()) y += p.gapBefore();
            int colour = p.colour() != 0 ? UiColors.readable(p.colour(), surface) : p.tone().on(surface);
            List<FormattedCharSequence> split = p.text().getString().isEmpty() ? List.of(FormattedCharSequence.EMPTY)
                : ui.font.split(p.text(), Math.max(1, width));
            for (FormattedCharSequence s : split) {
                out.add(new Line(s, colour, y));
                y += Ui.LINE;
            }
        }
        cachedW = width;
        cachedKey = key.toString();
        lines = out;
        return out;
    }

    private int total(List<Line> ls) {
        return ls.isEmpty() ? 0 : ls.getLast().y() + Ui.LINE;
    }

    @Override
    protected int prefW(Ui ui) {
        return 120;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return Math.max(Ui.LINE, Math.min(prefLines * Ui.LINE, total(wrap(ui, Math.max(1, width - 7)))));
    }

    private int textW() {
        return Math.max(1, w - 7);
    }

    private boolean scrolls() {
        return total(lines) > h;
    }

    /** Index of the first line so that the rest fills the box (the last screenful). */
    private int maxFirst() {
        if (lines.isEmpty()) return 0;
        int end = total(lines);
        for (int i = 0; i < lines.size(); i++) if (end - lines.get(i).y() <= h) return i;
        return lines.size() - 1;
    }

    @Override
    protected void arrange(Ui ui) {
        wrap(ui, textW());
        first = Mth.clamp(first, 0, maxFirst());
    }

    @Override
    public boolean interactive() {
        return scrolls();
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        List<Line> ls = wrap(ui, textW());
        first = Mth.clamp(first, 0, maxFirst());
        if (ls.isEmpty()) return;
        int base = ls.get(first).y();
        boolean shadow = surface == UiColors.Surface.DARK;
        for (int i = first; i < ls.size(); i++) {
            Line l = ls.get(i);
            int ly = y + l.y() - base;
            if (ly + Ui.LINE > y + h) break;
            Text.drawLine(ui, g, l.text(), x, ly, textW(), l.colour(), shadow);
        }
        if (scrolls()) {
            int bx = x + w - 5;
            g.fill(bx, y, bx + 5, y + h, 0xFF0A141E);
            int track = Math.max(8, h - 16);
            int thumb = Math.max(6, track * h / Math.max(1, total(ls)));
            int ty = y + 8 + (track - thumb) * first / Math.max(1, maxFirst());
            g.blitSprite(Ui.sprite("scroll_thumb"), bx, Math.min(ty, y + h - 8 - thumb), 5, thumb);
            Ui.icon(g, "up", bx - 1, y, first > 0 ? UiColors.CYAN : 0xFF3A5060);
            Ui.icon(g, "down", bx - 1, y + h - 8, first < maxFirst() ? UiColors.CYAN : 0xFF3A5060);
        }
    }

    public void scrollToTop() {
        first = 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!contains(mx, my) || !scrolls()) return false;
        first = Mth.clamp(first - (int) Math.signum(dy) * 3, 0, maxFirst());
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !scrolls() || mx < x + w - 7 || !contains(mx, my)) return false;
        int page = Math.max(1, h / Ui.LINE - 1);
        first = Mth.clamp(first + (my < y + h / 2.0 ? -page : page), 0, maxFirst());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        int page = Math.max(1, h / Ui.LINE - 1), before = first;
        switch (key) {
            case GLFW.GLFW_KEY_UP -> first--;
            case GLFW.GLFW_KEY_DOWN -> first++;
            case GLFW.GLFW_KEY_PAGE_UP -> first -= page;
            case GLFW.GLFW_KEY_PAGE_DOWN -> first += page;
            case GLFW.GLFW_KEY_HOME -> first = 0;
            case GLFW.GLFW_KEY_END -> first = maxFirst();
            default -> {
                return false;
            }
        }
        first = Mth.clamp(first, 0, maxFirst());
        return first != before;
    }

    @Override
    public boolean hasState() {
        return true;
    }

    @Override
    public int state() {
        return first;
    }

    @Override
    public void restore(int state) {
        first = Math.max(0, state);
    }

    @Override
    public Component narration() {
        MutableComponent all = Component.empty();
        for (Para p : paras.get()) all.append(p.text()).append(" ");
        return all;
    }
}

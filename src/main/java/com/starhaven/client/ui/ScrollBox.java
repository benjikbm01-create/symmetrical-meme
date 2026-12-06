package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A column that scrolls when its children do not fit: it shows whole children only (a line of text is never cut in
 * half), with a scroll bar and arrows when there is more above or below. Wheel to scroll; when focused, the arrow
 * keys and Page Up/Down scroll it. Children keep their full measured height, so wrapped text is never shortened here.
 */
public class ScrollBox extends UiNode {

    private final List<UiNode> kids;
    private final int gap;
    private int first;
    private int[] heights = new int[0];
    /** One past the last child in view. */
    private int last;

    public ScrollBox(int gap, UiNode... kids) {
        this.gap = gap;
        this.kids = new ArrayList<>(Arrays.stream(kids).filter(k -> k != null).toList());
    }

    public ScrollBox add(UiNode k) {
        if (k != null) kids.add(k);
        return this;
    }

    @Override
    public List<UiNode> kids() {
        return kids;
    }

    @Override
    protected int prefW(Ui ui) {
        int m = 0;
        for (UiNode k : kids) m = Math.max(m, k.measureW(ui));
        return m;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        int sum = Math.max(0, kids.size() - 1) * gap;
        for (UiNode k : kids) sum += k.measureH(ui, width);
        return sum;
    }

    private boolean scrolls() {
        return first > 0 || last < kids.size();
    }

    @Override
    public boolean interactive() {
        return scrolls();
    }

    private int maxFirst() {
        int sum = 0;
        for (int i = heights.length - 1; i >= 0; i--) {
            sum += heights[i] + (i < heights.length - 1 ? gap : 0);
            if (sum > h) return Math.min(heights.length - 1, i + 1);
        }
        return 0;
    }

    @Override
    protected void arrange(Ui ui) {
        int n = kids.size();
        heights = new int[n];
        int total = Math.max(0, n - 1) * gap;
        for (int i = 0; i < n; i++) total += heights[i] = kids.get(i).measureH(ui, w);
        int cw = w;
        if (total > h) {
            cw = w - 7;
            for (int i = 0; i < n; i++) heights[i] = kids.get(i).measureH(ui, cw);
        }
        first = Mth.clamp(first, 0, total > h ? maxFirst() : 0);
        int cy = y;
        last = first;
        for (int i = 0; i < n; i++) {
            UiNode k = kids.get(i);
            if (i == last && (cy + heights[i] <= y + h || i == first)) {
                // a child taller than the whole box still shows (its text is fitted to the box: "…" and a tooltip)
                k.layout(ui, x, cy, cw, Math.min(heights[i], y + h - cy), surface);
                cy += heights[i] + gap;
                last++;
            } else {
                k.layout(ui, -10_000, -10_000, 0, 0, surface);   // out of view: not drawn, not clickable, not focusable
            }
        }
    }

    @Override
    public void render(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hovered = contains(mouseX, mouseY);
        for (UiNode k : kids) if (k.w > 0 && k.h > 0) k.render(ui, g, mouseX, mouseY, partialTick);
        if (scrolls()) {
            int bx = x + w - 5;
            g.fill(bx, y, bx + 5, y + h, 0xFF0A141E);
            int track = Math.max(8, h - 16);
            int n = Math.max(1, kids.size());
            int thumb = Math.max(6, track * Math.max(1, last - first) / n);
            int ty = y + 8 + (track - thumb) * first / Math.max(1, maxFirst());
            g.blitSprite(Ui.sprite("scroll_thumb"), bx, Math.min(ty, y + h - 8 - thumb), 5, thumb);
            Ui.icon(g, "up", bx - 1, y, first > 0 ? UiColors.CYAN : 0xFF3A5060);
            Ui.icon(g, "down", bx - 1, y + h - 8, last < kids.size() ? UiColors.CYAN : 0xFF3A5060);
        }
        if (focused && interactive() && ui.keyboardFocus()) Ui.focusRing(g, x, y, w, h);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!contains(mx, my) || !scrolls()) return false;
        first = Mth.clamp(first - (int) Math.signum(dy), 0, maxFirst());
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !scrolls() || mx < x + w - 6 || !contains(mx, my)) return false;
        first = Mth.clamp(first + (my < y + h / 2.0 ? -1 : 1), 0, maxFirst());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        int before = first;
        switch (key) {
            case GLFW.GLFW_KEY_UP -> first--;
            case GLFW.GLFW_KEY_DOWN -> first++;
            case GLFW.GLFW_KEY_PAGE_UP -> first -= Math.max(1, last - first);
            case GLFW.GLFW_KEY_PAGE_DOWN -> first += Math.max(1, last - first);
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
        if (!interactive()) return null;
        MutableComponent all = Component.empty();
        for (UiNode k : kids) collect(k, all);
        return all;
    }

    /** A node's own narration, or (for layout containers) its children's, in order. */
    static void collect(UiNode n, MutableComponent out) {
        Component c = n.narration();
        if (c != null && !c.getString().isBlank()) {
            out.append(c).append(". ");
            return;
        }
        for (UiNode k : n.kids()) collect(k, out);
    }
}

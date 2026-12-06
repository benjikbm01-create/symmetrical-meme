package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A scrolling list of rows. It scrolls by whole rows, so a row is never cut in half (no text clipped mid-glyph); a
 * scroll bar with arrows shows when there is more. Mouse: click a row, wheel to scroll. Keyboard (when focused):
 * Up/Down/Page Up/Page Down/Home/End move the selection, Enter activates it.
 */
public class ListView<T> extends UiNode {

    @FunctionalInterface
    public interface RowPainter<T> {
        void paint(Ui ui, GuiGraphics g, T item, int x, int y, int w, int h, boolean selected, boolean hovered, int mouseX, int mouseY);
    }

    private final Supplier<List<T>> items;
    private final int rowH;
    private final RowPainter<T> painter;
    private final Function<T, Component> describe;
    private Supplier<T> selected = () -> null;
    private Consumer<T> onSelect = t -> {};
    @Nullable private Consumer<T> onActivate;
    private int scroll;
    private int prefRows = 4;
    /** A list to read, not to pick from: arrow keys scroll it. */
    private boolean scrollOnly;

    public ListView(Supplier<List<T>> items, int rowH, RowPainter<T> painter, Function<T, Component> describe) {
        this.items = items;
        this.rowH = rowH;
        this.painter = painter;
        this.describe = describe;
    }

    public ListView<T> selection(Supplier<T> selected, Consumer<T> onSelect) {
        this.selected = selected;
        this.onSelect = onSelect;
        return this;
    }

    public ListView<T> onActivate(Consumer<T> a) {
        this.onActivate = a;
        return this;
    }

    public ListView<T> scrollOnly() {
        this.scrollOnly = true;
        return this;
    }

    public ListView<T> rows(int n) {
        this.prefRows = n;
        return this;
    }

    public int scroll() {
        return scroll;
    }

    public void scrollTo(int row) {
        scroll = row;
    }

    @Override
    public boolean interactive() {
        return !scrollOnly || items.get().size() > visible();
    }

    @Override
    public boolean hasState() {
        return true;
    }

    @Override
    public int state() {
        return scroll;
    }

    @Override
    public void restore(int state) {
        scroll = Math.max(0, state);
    }

    @Override
    protected int prefW(Ui ui) {
        return 80;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return Math.max(1, Math.min(prefRows, items.get().size())) * rowH;
    }

    private int visible() {
        return Math.max(1, h / rowH);
    }

    private boolean scrolls() {
        return items.get().size() > visible();
    }

    private void clampScroll() {
        scroll = Mth.clamp(scroll, 0, Math.max(0, items.get().size() - visible()));
    }

    private void reveal(int index) {
        if (index < scroll) scroll = index;
        if (index >= scroll + visible()) scroll = index - visible() + 1;
        clampScroll();
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        List<T> list = items.get();
        clampScroll();
        T sel = selected.get();
        int rw = scrolls() ? w - 6 : w;
        for (int i = 0; i < visible() && scroll + i < list.size(); i++) {
            T item = list.get(scroll + i);
            int ry = y + i * rowH;
            boolean isSel = Objects.equals(item, sel);
            boolean hov = mouseX >= x && mouseX < x + rw && mouseY >= ry && mouseY < ry + rowH;
            if (isSel) {
                g.fill(x, ry, x + rw, ry + rowH, 0xFF102458);   // dark enough for DIM and WARN text (4.5:1), and unlike any text shadow
                g.fill(x, ry, x + 2, ry + rowH, UiColors.TEAL);
            } else if (hov && !scrollOnly) {
                g.fill(x, ry, x + rw, ry + rowH, 0xFF17303F);
            }
            painter.paint(ui, g, item, x + 3, ry, rw - 4, rowH, isSel, hov, mouseX, mouseY);
        }
        if (scrolls()) {
            int bx = x + w - 5;
            g.fill(bx, y, bx + 5, y + h, 0xFF0A141E);
            int track = Math.max(8, h - 16);
            int thumb = Math.max(6, track * visible() / Math.max(1, list.size()));
            int ty = y + 8 + (track - thumb) * scroll / Math.max(1, list.size() - visible());
            g.blitSprite(Ui.sprite("scroll_thumb"), bx, ty, 5, thumb);
            Ui.icon(g, "up", bx - 1, y, scroll > 0 ? UiColors.CYAN : 0xFF3A5060);
            Ui.icon(g, "down", bx - 1, y + h - 8, scroll + visible() < list.size() ? UiColors.CYAN : 0xFF3A5060);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !contains(mx, my)) return false;
        List<T> list = items.get();
        if (scrolls() && mx >= x + w - 6) {
            scroll += my < y + h / 2.0 ? -visible() : visible();
            clampScroll();
            return true;
        }
        int i = scroll + (int) ((my - y) / rowH);
        if (scrollOnly) return false;
        if (i >= 0 && i < list.size()) {
            if (owner != null) owner.click();
            onSelect.accept(list.get(i));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!contains(mx, my)) return false;
        scroll -= (int) Math.signum(dy);
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        List<T> list = items.get();
        if (list.isEmpty()) return false;
        if (scrollOnly) {
            int before = scroll;
            if (key == GLFW.GLFW_KEY_UP) scroll--;
            else if (key == GLFW.GLFW_KEY_DOWN) scroll++;
            else if (key == GLFW.GLFW_KEY_PAGE_UP) scroll -= visible();
            else if (key == GLFW.GLFW_KEY_PAGE_DOWN) scroll += visible();
            else return false;
            clampScroll();
            return scroll != before;
        }
        T curSel = selected.get();
        int cur = curSel == null ? -1 : list.indexOf(curSel);
        int next = switch (key) {
            case GLFW.GLFW_KEY_UP -> cur - 1;
            case GLFW.GLFW_KEY_DOWN -> cur + 1;
            case GLFW.GLFW_KEY_PAGE_UP -> cur - visible();
            case GLFW.GLFW_KEY_PAGE_DOWN -> cur + visible();
            case GLFW.GLFW_KEY_HOME -> 0;
            case GLFW.GLFW_KEY_END -> list.size() - 1;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (onActivate != null && cur >= 0) {
                    if (owner != null) owner.click();
                    onActivate.accept(list.get(cur));
                    yield Integer.MIN_VALUE;
                }
                yield Integer.MIN_VALUE + 1;
            }
            default -> Integer.MAX_VALUE;
        };
        if (next == Integer.MAX_VALUE || next == Integer.MIN_VALUE + 1) return false;
        if (next == Integer.MIN_VALUE) return true;
        // at either end the arrow key leaves the list (focus moves on), as in vanilla lists
        if ((key == GLFW.GLFW_KEY_UP && cur <= 0) || (key == GLFW.GLFW_KEY_DOWN && cur >= list.size() - 1)) return false;
        next = Mth.clamp(next, 0, list.size() - 1);
        onSelect.accept(list.get(next));
        reveal(next);
        return true;
    }

    @Override
    public Component narration() {
        List<T> list = items.get();
        T sel = selected.get();
        int i = sel == null ? -1 : list.indexOf(sel);
        if (scrollOnly) {
            net.minecraft.network.chat.MutableComponent all = Component.empty();
            for (T t : list) all.append(describe.apply(t)).append(". ");
            return all;
        }
        if (sel == null || i < 0) return Component.translatable("narration.starhaven.ui.list", list.size());
        return Component.translatable("narration.starhaven.ui.list_item", describe.apply(sel), i + 1, list.size());
    }
}

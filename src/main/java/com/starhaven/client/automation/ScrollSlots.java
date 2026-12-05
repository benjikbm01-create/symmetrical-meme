package com.starhaven.client.automation;

import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiNode;
import com.starhaven.mixin.client.SlotAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A grid of many menu slots that scrolls by whole rows (the Storage Vault's 108): it shows as many rows as fit, only
 * the slots that pass {@code shown} (the search), and moves every other slot of the grid out of reach, every frame —
 * so a hidden slot can never be clicked. Wheel or the arrow keys (when focused) scroll it; a scroll bar shows where you are.
 */
public class ScrollSlots extends UiNode {

    private final List<Slot> slots;
    private final int cols;
    private final Supplier<Predicate<Slot>> shown;
    private int first;           // first visible row
    private int rowsFit = 1;
    private List<Slot> visible = List.of();

    private final java.util.function.IntSupplier originX, originY;

    /** {@code originX/Y}: the screen's left/top (slot positions are relative to them). */
    public ScrollSlots(List<Slot> slots, int cols, Supplier<Predicate<Slot>> shown, java.util.function.IntSupplier originX,
                       java.util.function.IntSupplier originY) {
        this.originX = originX;
        this.originY = originY;
        this.slots = slots;
        this.cols = cols;
        this.shown = shown;
    }

    @Override
    public boolean interactive() {
        return rows() > rowsFit;
    }

    private int rows() {
        return (visible.size() + cols - 1) / cols;
    }

    public int shownCount() {
        return visible.size();
    }

    @Override
    protected int prefW(Ui ui) {
        return cols * 18 + 8;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 3 * 18;
    }

    @Override
    protected void arrange(Ui ui) {
        Predicate<Slot> p = shown.get();
        List<Slot> v = new ArrayList<>();
        for (Slot s : slots) if (p.test(s)) v.add(s);
        visible = v;
        rowsFit = Math.max(1, h / 18);
        first = Math.max(0, Math.min(first, rows() - rowsFit));
        int gw = cols * 18;
        int ox = x + Math.max(0, (w - 8 - gw) / 2);
        for (Slot s : slots) {
            ((SlotAccessor) s).starhaven$setX(-10_000);
            ((SlotAccessor) s).starhaven$setY(-10_000);
        }
        for (int i = first * cols; i < Math.min(v.size(), (first + rowsFit) * cols); i++) {
            int r = i / cols - first, c = i % cols;
            SlotAccessor a = (SlotAccessor) v.get(i);
            a.starhaven$setX(ox + c * 18 + 1 - originX.getAsInt());
            a.starhaven$setY(y + r * 18 + 1 - originY.getAsInt());
        }
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int gw = cols * 18;
        int ox = x + Math.max(0, (w - 8 - gw) / 2);
        for (int i = first * cols; i < Math.min(visible.size(), (first + rowsFit) * cols); i++) {
            int r = i / cols - first, c = i % cols;
            g.blitSprite(Ui.sprite("slot"), ox + c * 18, y + r * 18, 18, 18);
        }
        // scroll bar: the track and a thumb sized to the share in view
        int tx = ox + gw + 3;
        g.fill(tx, y, tx + 4, y + rowsFit * 18, UiColors.PANEL_SH);
        int total = Math.max(1, rows());
        if (total > rowsFit) {
            int th = Math.max(6, rowsFit * 18 * rowsFit / total);
            int ty = y + (rowsFit * 18 - th) * first / Math.max(1, total - rowsFit);
            g.fill(tx, ty, tx + 4, ty + th, UiColors.TEAL_DK);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!contains(mx, my)) return false;
        first = Math.max(0, Math.min(first - (int) Math.signum(dy), Math.max(0, rows() - rowsFit)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        int max = Math.max(0, rows() - rowsFit);
        switch (key) {
            case GLFW.GLFW_KEY_UP -> first = Math.max(0, first - 1);
            case GLFW.GLFW_KEY_DOWN -> first = Math.min(max, first + 1);
            case GLFW.GLFW_KEY_PAGE_UP -> first = Math.max(0, first - rowsFit);
            case GLFW.GLFW_KEY_PAGE_DOWN -> first = Math.min(max, first + rowsFit);
            case GLFW.GLFW_KEY_HOME -> first = 0;
            case GLFW.GLFW_KEY_END -> first = max;
            default -> { return false; }
        }
        return true;
    }

    @Override
    public Component narration() {
        return Component.translatable("narration.starhaven.auto.vault_rows", first + 1, Math.min(rows(), first + rowsFit), Math.max(1, rows()),
            visible.size());
    }
}

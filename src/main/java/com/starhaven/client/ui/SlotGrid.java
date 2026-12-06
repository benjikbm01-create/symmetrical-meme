package com.starhaven.client.ui;

import com.starhaven.mixin.client.SlotAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Item slots placed by the layout (menu screens only). The menu's slots keep their server-side meaning; only where the
 * client draws them (and where clicks land) moves, through {@link SlotAccessor}. A grid of {@code cols} columns; the
 * player inventory gets a small gap before the hotbar row. A single machine slot can be drawn large with an icon hint
 * while it is empty.
 */
public class SlotGrid extends UiNode {

    private final List<Slot> slots;
    private final int cols;
    /** A 4 px gap after this many rows (the hotbar), or 0. */
    private final int gapAfterRows;
    private boolean big;
    @Nullable private String emptyIcon;
    @Nullable private Component says;
    /** What belongs in an empty slot, drawn faded (e.g. the observatory's calibration sample). */
    @Nullable private java.util.function.IntFunction<net.minecraft.world.item.ItemStack> ghost;

    public SlotGrid(List<Slot> slots, int cols, int gapAfterRows) {
        this.slots = slots;
        this.cols = Math.max(1, cols);
        this.gapAfterRows = gapAfterRows;
    }

    /** The 36 player-inventory slots: 3 rows, a gap, the hotbar. */
    public static SlotGrid inventory(List<Slot> playerSlots) {
        return new SlotGrid(playerSlots, 9, 3);
    }

    /** One machine slot, drawn large (26 px) with a faint icon while empty. */
    public static SlotGrid single(Slot slot, String emptyIcon, Component narration) {
        SlotGrid g = new SlotGrid(List.of(slot), 1, 0);
        g.big = true;
        g.emptyIcon = emptyIcon;
        g.says = narration;
        return g;
    }

    /** The slots shown now (a vehicle's cargo grows with its upgrades: inactive slots take no room). */
    private List<Slot> shown() {
        List<Slot> out = new java.util.ArrayList<>(slots.size());
        for (Slot s : slots) if (s.isActive()) out.add(s);
        return out;
    }

    /** Draws a faded item in each empty slot (index in this grid → what goes there, or empty). */
    public SlotGrid ghost(java.util.function.IntFunction<net.minecraft.world.item.ItemStack> ghost) {
        this.ghost = ghost;
        return this;
    }

    private int rows() {
        return (shown().size() + cols - 1) / cols;
    }

    private int cell() {
        return big ? 26 : 18;
    }

    @Override
    protected int prefW(Ui ui) {
        return Math.min(cols, Math.max(1, shown().size())) * cell();
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return rows() * cell() + (gapAfterRows > 0 && rows() > gapAfterRows ? 4 : 0);
    }

    @Override
    protected void arrange(Ui ui) {
        List<Slot> shown = shown();
        for (Slot s : slots) {
            if (s.isActive()) continue;
            ((SlotAccessor) s).starhaven$setX(-10_000);
            ((SlotAccessor) s).starhaven$setY(-10_000);
        }
        int gw = Math.min(cols, shown.size()) * cell();
        int ox = x + Math.max(0, (w - gw) / 2);
        int oy = y + Math.max(0, (h - prefH(ui, w)) / 2);
        for (int i = 0; i < shown.size(); i++) {
            int r = i / cols, c = i % cols;
            int sx = ox + c * cell(), sy = oy + r * cell() + (gapAfterRows > 0 && r >= gapAfterRows ? 4 : 0);
            int inset = big ? 5 : 1;
            SlotAccessor a = (SlotAccessor) shown.get(i);
            a.starhaven$setX(sx + inset - ui.originX);
            a.starhaven$setY(sy + inset - ui.originY);
        }
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        for (Slot s : slots) {
            if (!s.isActive()) continue;
            int sx = s.x + ui.originX - (big ? 5 : 1), sy = s.y + ui.originY - (big ? 5 : 1);
            g.blitSprite(Ui.sprite(big ? "slot_big" : "slot"), sx, sy, cell(), cell());
            if (ghost != null && !s.hasItem()) {
                net.minecraft.world.item.ItemStack want = ghost.apply(slots.indexOf(s));
                if (want != null && !want.isEmpty()) {
                    int in = big ? 5 : 1;
                    g.renderFakeItem(want, sx + in, sy + in);
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    g.fill(sx + in, sy + in, sx + in + 16, sy + in + 16, 0xA0C6CED4);
                    g.pose().popPose();
                    continue;
                }
            }
            if (big && emptyIcon != null && !s.hasItem()) Ui.icon(g, emptyIcon, sx + 9, sy + 9, 0xFF5E5E5E);
        }
    }

    @Nullable
    @Override
    public Component narration() {
        if (says == null) return null;
        Slot s = slots.getFirst();
        return s.hasItem() ? Component.translatable("narration.starhaven.ui.slot_full", says, s.getItem().getCount(), s.getItem().getHoverName())
            : Component.translatable("narration.starhaven.ui.slot_empty", says);
    }
}

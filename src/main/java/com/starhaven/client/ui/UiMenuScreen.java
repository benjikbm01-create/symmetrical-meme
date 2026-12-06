package com.starhaven.client.ui;

import com.starhaven.mixin.client.SlotAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Base of a Stage 7 screen with item slots (machines). Like {@link UiScreen} it fills the window minus a margin; the
 * menu's slots are placed by {@link SlotGrid} nodes in the layout (slots no node shows are moved out of reach).
 * Item tooltips, dragging, shift-clicks and number keys work as in any vanilla container screen.
 */
public abstract class UiMenuScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    protected Ui ui;
    protected float uiScale = 1f;

    protected UiMenuScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected abstract UiNode build(Ui ui);

    public Ui ui() {
        return ui;
    }

    /** The menu's slots from {@code from} (inclusive) to {@code to} (exclusive). */
    protected List<Slot> slots(int from, int to) {
        return menu.slots.subList(from, Math.min(to, menu.slots.size()));
    }

    @Override
    protected void init() {
        uiScale = UiScale.factor();
        width = Math.round(minecraft.getWindow().getGuiScaledWidth() / uiScale);
        height = Math.round(minecraft.getWindow().getGuiScaledHeight() / uiScale);
        int m = UiScreen.margin(width, height);
        imageWidth = width - 2 * m;
        imageHeight = height - 2 * m;
        super.init();
        ui = new Ui(this, font);
        ui.scale = uiScale;
        ui.originX = leftPos;
        ui.originY = topPos;
        for (Slot s : menu.slots) {
            ((SlotAccessor) s).starhaven$setX(-10_000);
            ((SlotAccessor) s).starhaven$setY(-10_000);
        }
        ui.setRoot(build(ui));
        for (UiNode n : ui.nodes()) addWidget(n);
        layoutNow();
    }

    protected void layoutNow() {
        ui.originX = leftPos;
        ui.originY = topPos;
        ui.layout(leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void rebuildWidgets() {
        String focus = UiScreen.focusedId(getFocused());
        java.util.Map<String, Integer> state = ui == null ? java.util.Map.of() : ui.saveState();
        super.rebuildWidgets();
        ui.restoreState(state);
        UiScreen.refocus(this, ui, focus);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        layoutNow();
        ui.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean scaled = uiScale != 1f;
        if (scaled) {
            g.pose().pushPose();
            g.pose().scale(uiScale, uiScale, 1);
            mouseX = (int) Math.floor(mouseX / uiScale);
            mouseY = (int) Math.floor(mouseY / uiScale);
        }
        TextAudit.boxScale = uiScale;
        try {
            super.render(g, mouseX, mouseY, partialTick);
            if (hoveredSlot != null && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) renderTooltip(g, mouseX, mouseY);
            else ui.renderTooltip(g);
        } finally {
            TextAudit.boxScale = 1f;
            if (scaled) g.pose().popPose();
        }
    }

    /** Item tooltips: kept inside this screen's own (possibly larger) pixels. */
    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {
        if (uiScale == 1f) {
            super.renderTooltip(g, x, y);
            return;
        }
        if (!menu.getCarried().isEmpty() || hoveredSlot == null || !hoveredSlot.hasItem()) return;
        java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
        for (Component c : getTooltipFromContainerItem(hoveredSlot.getItem())) lines.add(c.getVisualOrderText());
        g.renderTooltip(font, lines, ui.positioner(), x, y);
    }

    // larger text: the mouse arrives in GUI pixels; the screen thinks in its own, bigger pixels
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return super.mouseClicked(mx / uiScale, my / uiScale, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return super.mouseReleased(mx / uiScale, my / uiScale, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return super.mouseDragged(mx / uiScale, my / uiScale, button, dx / uiScale, dy / uiScale);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        return super.mouseScrolled(mx / uiScale, my / uiScale, dx, dy);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        super.mouseMoved(mx / uiScale, my / uiScale);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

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
        int m = UiScreen.margin(width, height);
        imageWidth = width - 2 * m;
        imageHeight = height - 2 * m;
        super.init();
        ui = new Ui(this, font);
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
        super.rebuildWidgets();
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
        super.render(g, mouseX, mouseY, partialTick);
        if (hoveredSlot != null && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) renderTooltip(g, mouseX, mouseY);
        else ui.renderTooltip(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

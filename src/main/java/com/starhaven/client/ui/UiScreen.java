package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Base of a Stage 7 screen without item slots: it fills the window minus a small margin, builds its node tree in
 * {@link #build} and lays it out from the space the GUI scale leaves, every frame. Focus survives rebuilds (resize, new
 * server data) when the focused node has an {@link UiNode#id id}.
 */
public abstract class UiScreen extends Screen {

    protected Ui ui;

    protected UiScreen(Component title) {
        super(title);
    }

    /** The screen's node tree (called on open, on resize and on {@link #rebuildWidgets}). */
    protected abstract UiNode build(Ui ui);

    /** The margin around a full-screen panel: 4 to 12 GUI pixels, more on bigger windows. */
    public static int margin(int width, int height) {
        return Mth.clamp(Math.min(width, height) / 40, 4, 12);
    }

    public Ui ui() {
        return ui;
    }

    @Override
    protected void init() {
        ui = new Ui(this, font);
        ui.setRoot(build(ui));
        for (UiNode n : ui.nodes()) addWidget(n);
        layoutNow();
    }

    protected void layoutNow() {
        int m = margin(width, height);
        ui.layout(m, m, width - 2 * m, height - 2 * m);
    }

    @Override
    protected void rebuildWidgets() {
        String focus = focusedId(getFocused());
        super.rebuildWidgets();
        refocus(this, ui, focus);
    }

    @Nullable
    static String focusedId(@Nullable GuiEventListener f) {
        return f instanceof UiNode n ? n.id() : null;
    }

    static void refocus(Screen screen, Ui ui, @Nullable String id) {
        if (id == null || ui == null) return;
        UiNode n = ui.find(id);
        if (n != null && n.interactive()) screen.setFocused(n);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        layoutNow();
        ui.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ui.renderTooltip(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

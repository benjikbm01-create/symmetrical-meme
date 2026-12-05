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
    /** Larger text: this screen is drawn at this factor of the GUI scale ({@link UiScale}); 1 normally. */
    protected float uiScale = 1f;

    protected UiScreen(Component title) {
        super(title);
    }

    /** Whether "larger text" scales this screen (the HUD editor works in the HUD's own pixels). */
    protected boolean largerText() {
        return true;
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
        uiScale = largerText() ? UiScale.factor() : 1f;
        width = Math.round(minecraft.getWindow().getGuiScaledWidth() / uiScale);
        height = Math.round(minecraft.getWindow().getGuiScaledHeight() / uiScale);
        ui = new Ui(this, font);
        ui.scale = uiScale;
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
        java.util.Map<String, Integer> state = ui == null ? java.util.Map.of() : ui.saveState();
        super.rebuildWidgets();
        ui.restoreState(state);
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
            renderOver(g, mouseX, mouseY, partialTick);
            ui.renderTooltip(g);
        } finally {
            TextAudit.boxScale = 1f;
            if (scaled) g.pose().popPose();
        }
    }

    /** Drawn after the widgets and before the tooltip (in the screen's own scale). */
    protected void renderOver(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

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

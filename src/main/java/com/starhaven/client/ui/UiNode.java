package com.starhaven.client.ui;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * One box of a Stage 7 screen. The screen builds a tree of nodes once (on open and on resize) and lays it out every
 * frame from the space it has: each node says how wide it would like to be ({@link #prefW}) and how tall it needs to be
 * for a given width ({@link #prefH}); containers ({@link Flex}, {@link Frame}) share their box among their children.
 * Nothing is placed by hand-tuned pixels.
 *
 * <p>Nodes are also vanilla {@link GuiEventListener}s and {@link NarratableEntry}s: interactive ones take part in Tab /
 * arrow-key focus navigation and Enter activation, and every node with something to say is read by the narrator when
 * hovered or focused.
 */
public abstract class UiNode implements GuiEventListener, NarratableEntry {

    /** Where the layout put this node (GUI pixels). */
    public int x, y, w, h;
    /** Share of the leftover space along the parent's axis (0 = only what it asks for). */
    protected float grow;
    protected int fixedW = -1, fixedH = -1, minW, minH, maxW = Integer.MAX_VALUE, maxH = Integer.MAX_VALUE;
    /** Cross-axis placement inside a {@link Flex}: stretch (default), start, centre or end. */
    protected Flex.Align align = Flex.Align.STRETCH;
    /** The surface under this node (light plating, title strip or dark display), set by the enclosing {@link Frame}. */
    protected UiColors.Surface surface = UiColors.Surface.LIGHT;
    protected boolean hovered, focused;
    /** Optional identity: focus returns to the node with the same id after the tree is rebuilt. */
    @Nullable protected String id;
    @Nullable protected Supplier<Component> tooltip;
    /** The screen state this node belongs to (set when the tree is handed to {@link Ui#setRoot}). */
    @Nullable protected Ui owner;

    // ------------------------------------------------------------------ fluent setup

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T grow(float g) {
        this.grow = g;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T width(int w) {
        this.fixedW = w;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T height(int h) {
        this.fixedH = h;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T size(int w, int h) {
        this.fixedW = w;
        this.fixedH = h;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T min(int w, int h) {
        this.minW = w;
        this.minH = h;
        return (T) this;
    }

    /** The most a growing node takes along its parent's axis (the rest stays free; justify the parent to centre). */
    @SuppressWarnings("unchecked")
    public <T extends UiNode> T max(int w, int h) {
        this.maxW = w;
        this.maxH = h;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T align(Flex.Align a) {
        this.align = a;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T id(String id) {
        this.id = id;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends UiNode> T tooltip(Supplier<Component> tip) {
        this.tooltip = tip;
        return (T) this;
    }

    @Nullable
    public String id() {
        return id;
    }

    // ------------------------------------------------------------------ layout

    public List<UiNode> kids() {
        return List.of();
    }

    public final int measureW(Ui ui) {
        return fixedW >= 0 ? fixedW : Math.max(minW, prefW(ui));
    }

    public final int measureH(Ui ui, int width) {
        return fixedH >= 0 ? fixedH : Math.max(minH, prefH(ui, width));
    }

    /** The width this node would like (its content's natural width). */
    protected int prefW(Ui ui) {
        return 0;
    }

    /** The height this node needs at the given width (wrapped text grows taller when narrower). */
    protected int prefH(Ui ui, int width) {
        return 0;
    }

    public final void layout(Ui ui, int x, int y, int w, int h, UiColors.Surface surface) {
        this.x = x;
        this.y = y;
        this.w = Math.max(0, w);
        this.h = Math.max(0, h);
        this.surface = surface;
        arrange(ui);
    }

    /** Containers place their children here. */
    protected void arrange(Ui ui) {}

    // ------------------------------------------------------------------ drawing

    public void render(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hovered = contains(mouseX, mouseY);
        draw(ui, g, mouseX, mouseY, partialTick);
        for (UiNode k : kids()) k.render(ui, g, mouseX, mouseY, partialTick);
        if (focused && interactive() && ui.keyboardFocus()) Ui.focusRing(g, x, y, w, h);
        if (tooltip != null && (hovered || focused && interactive() && ui.keyboardFocus())) {
            Component t = tooltip.get();
            if (t != null && !t.getString().isEmpty()) ui.tooltip(t, hovered ? mouseX : x + w / 2, hovered ? mouseY : y + h);
        }
    }

    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    public boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ interaction (vanilla focus system)

    /** Clickable / focusable nodes (buttons, tabs, lists) return true. */
    public boolean interactive() {
        return false;
    }

    /** An interactive node that is greyed out right now. */
    public boolean enabled() {
        return true;
    }

    @Override
    public boolean isMouseOver(double mx, double my) {
        return interactive() && contains(mx, my);
    }

    @Override
    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    @Override
    public boolean isFocused() {
        return focused;
    }

    @Nullable
    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent event) {
        if (!interactive() || !enabled() || w <= 0 || h <= 0) return null;
        return !isFocused() ? ComponentPath.leaf(this) : null;
    }

    @Override
    public ScreenRectangle getRectangle() {
        return new ScreenRectangle(x, y, w, h);
    }

    // ------------------------------------------------------------------ state kept across rebuilds (scroll positions)

    public boolean hasState() {
        return false;
    }

    public int state() {
        return 0;
    }

    public void restore(int state) {}

    // ------------------------------------------------------------------ narration

    /** What the narrator says for this node (label, value, state), or null for decoration. */
    @Nullable
    public Component narration() {
        return null;
    }

    @Override
    public NarrationPriority narrationPriority() {
        if (focused && interactive()) return NarrationPriority.FOCUSED;
        return hovered ? NarrationPriority.HOVERED : NarrationPriority.NONE;
    }

    @Override
    public boolean isActive() {
        return narration() != null;
    }

    @Override
    public void updateNarration(NarrationElementOutput out) {
        Component n = narration();
        if (n != null) out.add(NarratedElementType.TITLE, n);
        if (interactive() && focused) out.add(NarratedElementType.USAGE, Component.translatable(enabled()
            ? "narration.starhaven.ui.activate" : "narration.starhaven.ui.unavailable"));
    }
}

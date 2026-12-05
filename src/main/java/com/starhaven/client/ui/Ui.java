package com.starhaven.client.ui;

import com.starhaven.Starhaven;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One screen's framework state: the node tree, the font, hover/focus state and the tooltip of this frame. Screens use it
 * through {@link UiScreen} (plain screens) or {@link UiMenuScreen} (screens with item slots).
 *
 * <p>Converting a screen: extend one of those, build the tree in {@code build(Ui)} from {@link Flex} rows/columns,
 * {@link Frame}s and leaves ({@link Text}, {@link UiButton}, {@link Bar}, {@link Chip}, {@link ListView},
 * {@link SlotGrid}, {@link Paint}…), and never call {@code drawString} directly: text goes through {@link Text}
 * (or {@link #text} for text on a picture), which keeps it inside its box.
 */
public final class Ui {

    /** Line pitch of text (the vanilla font is 9 px tall). */
    public static final int LINE = 10;

    public final Minecraft mc;
    public final Font font;
    public final Screen screen;
    private UiNode root;
    private final List<UiNode> nodes = new ArrayList<>();
    /** Larger text: the screen's drawing scale (1 normally). */
    float scale = 1f;
    /** Menu screens: GUI position of the slot origin (leftPos, topPos). */
    int originX, originY;
    @Nullable private List<FormattedCharSequence> tooltip;
    private int tooltipX, tooltipY;

    public Ui(Screen screen, Font font) {
        this.mc = Minecraft.getInstance();
        this.screen = screen;
        this.font = font;
    }

    public void setRoot(UiNode root) {
        this.root = root;
        nodes.clear();
        collect(root);
    }

    private void collect(UiNode n) {
        n.owner = this;
        nodes.add(n);
        for (UiNode k : n.kids()) collect(k);
    }

    public UiNode root() {
        return root;
    }

    /** Every node, in tree order (that is also the Tab order). */
    public List<UiNode> nodes() {
        return nodes;
    }

    @Nullable
    public UiNode find(String id) {
        for (UiNode n : nodes) if (id.equals(n.id())) return n;
        return null;
    }

    public void layout(int x, int y, int w, int h) {
        root.layout(this, x, y, w, h, UiColors.Surface.LIGHT);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        tooltip = null;
        root.render(this, g, mouseX, mouseY, partialTick);
    }

    /** Draws this frame's tooltip (call last, above everything). */
    public void renderTooltip(GuiGraphics g) {
        if (tooltip != null) g.renderTooltip(font, tooltip, positioner(), tooltipX, tooltipY);
    }

    /** Places tooltips inside this screen (its own pixels, which are bigger with "larger text"). */
    public net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner positioner() {
        return (sw, sh, x, y, w, h) -> {
            int W = screen.width, H = screen.height;
            int tx = x + 12, ty = y - 12;
            if (tx + w > W - 4) tx = Math.max(4, x - 12 - w);
            if (tx + w > W - 4) tx = Math.max(4, W - 4 - w);
            if (ty + h + 3 > H) ty = H - h - 3;
            if (ty < 4) ty = 4;
            return new org.joml.Vector2i(tx, ty);
        };
    }

    /** Saves scroll positions (and other per-node state) by node id, so a rebuild keeps them. */
    public java.util.Map<String, Integer> saveState() {
        java.util.Map<String, Integer> out = new java.util.HashMap<>();
        for (UiNode n : nodes) if (n.id() != null && n.hasState()) out.put(n.id(), n.state());
        return out;
    }

    public void restoreState(java.util.Map<String, Integer> state) {
        if (state.isEmpty()) return;
        for (UiNode n : nodes) {
            Integer v = n.id() == null ? null : state.get(n.id());
            if (v != null && n.hasState()) n.restore(v);
        }
    }

    public boolean hasTooltip() {
        return tooltip != null;
    }

    public void tooltip(Component text, int x, int y) {
        tooltip = font.split(text, Math.max(120, Math.min(260, screen.width / 2)));
        tooltipX = x;
        tooltipY = y;
    }

    public void tooltip(List<Component> lines, int x, int y) {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component c : lines) out.addAll(font.split(c, Math.max(120, Math.min(260, screen.width / 2))));
        tooltip = out;
        tooltipX = x;
        tooltipY = y;
    }

    /** Whether focus outlines show (the last input came from the keyboard). */
    public boolean keyboardFocus() {
        return mc.getLastInputType().isKeyboard();
    }

    public void click() {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    /** Text fitted into a box on a picture or map (the same rules as {@link Text}). */
    public void text(GuiGraphics g, Component text, int x, int y, int w, int h, int colour, boolean shadow, Text.HAlign align,
                     int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        Text.draw(this, g, text, x, y, w, h, colour, shadow, 1, align, hover, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ sprites

    private static final ResourceLocation FOCUS = Starhaven.id("ui/focus");

    public static ResourceLocation sprite(String name) {
        return Starhaven.id("ui/" + name);
    }

    public static void focusRing(GuiGraphics g, int x, int y, int w, int h) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.blitSprite(FOCUS, x - 1, y - 1, w + 2, h + 2);
        g.pose().popPose();
    }

    /** An 8x8 icon sprite tinted with {@code colour}. */
    /**
     * A clip area in this screen's own pixels. Vanilla's scissor ignores the pose, so under "larger text" (a scaled pose)
     * the rectangle is moved through the pose here first.
     */
    public static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
        org.joml.Matrix4f m = g.pose().last().pose();
        org.joml.Vector4f a = m.transform(new org.joml.Vector4f(x0, y0, 0, 1)), b = m.transform(new org.joml.Vector4f(x1, y1, 0, 1));
        g.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y));
    }

    public static void icon(GuiGraphics g, String name, int x, int y, int colour) {
        g.setColor(((colour >> 16) & 0xFF) / 255f, ((colour >> 8) & 0xFF) / 255f, (colour & 0xFF) / 255f, 1f);
        g.blitSprite(sprite("icon_" + name), x, y, 8, 8);
        g.setColor(1, 1, 1, 1);
    }
}

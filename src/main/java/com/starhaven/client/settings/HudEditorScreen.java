package com.starhaven.client.settings;

import com.starhaven.client.hud.Hud;
import com.starhaven.client.hud.HudElement;
import com.starhaven.client.hud.HudSlots;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

/**
 * HUD editor (Stage 7): every Starhaven HUD element drawn where it goes now, with sample content when it has nothing to
 * show. Drag one to pin it anywhere; the mouse wheel over it (or + / -) changes its size; H hides or shows it (hidden ones
 * stay here, dimmed, so they can be brought back); A puts it back on "auto". The arrow keys nudge the chosen one (Shift:
 * 10 px). The small panel names the chosen element and has the same actions as buttons. Saved per client on Done.
 */
public class HudEditorScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.hudeditor.";
    @Nullable private final Screen parent;
    private final Map<HudElement, int[]> rects = new EnumMap<>(HudElement.class);
    @Nullable private HudElement selected = HudElement.OXYGEN;
    @Nullable private HudElement dragging;
    private double dragDx, dragDy;
    /** The panel sits high or low, whichever covers less of the element being moved. */
    private boolean panelLow;

    public HudEditorScreen(@Nullable Screen parent) {
        super(Component.translatable(K + "title"));
        this.parent = parent;
    }

    @Override
    protected boolean largerText() {
        return false;
    }

    @Override
    public void onClose() {
        ClientSettings.save();
        minecraft.setScreen(parent);
    }

    private ClientSettings.HudPlace place(HudElement e) {
        return ClientSettings.hud(e.id());
    }

    @Override
    protected UiNode build(Ui ui) {
        UiButton hide = new UiButton(() -> Component.translatable(selected != null && !place(selected).visible() ? K + "show" : K + "hide"), () -> toggle())
            .kind(UiButton.Kind.LIGHT).icon("eye").enabledWhen(() -> selected != null).id("hide");
        UiButton auto = new UiButton(() -> Component.translatable(K + "auto"), () -> auto()).kind(UiButton.Kind.LIGHT).icon("reset")
            .enabledWhen(() -> selected != null && place(selected).custom()).id("auto");
        UiButton smaller = new UiButton(() -> Component.translatable(K + "smaller"), () -> scale(-0.1f)).kind(UiButton.Kind.LIGHT).icon("minus").iconOnly()
            .enabledWhen(() -> selected != null).id("smaller");
        UiButton bigger = new UiButton(() -> Component.translatable(K + "bigger"), () -> scale(0.1f)).kind(UiButton.Kind.LIGHT).icon("plus").iconOnly()
            .enabledWhen(() -> selected != null).id("bigger");
        UiButton reset = new UiButton(() -> Component.translatable(K + "reset_all"), () -> {
            ClientSettings.resetHud();
        }).kind(UiButton.Kind.LIGHT).icon("reset").id("reset_all");
        UiButton done = new UiButton(() -> Component.translatable("gui.done"), this::onClose).icon("check").id("done");
        Flex panel = Flex.col(3,
            Text.of(this.title).tone(Tone.TITLE),
            Text.of(() -> selected == null ? Component.translatable(K + "none")
                : Component.translatable(K + "selected", Component.translatable(selected.key()), Math.round(place(selected).scale() * 100),
                Component.translatable(place(selected).visible() ? K + "visible" : K + "hidden"),
                Component.translatable(place(selected).custom() ? K + "pinned" : K + "auto_place"))).wrap().tone(Tone.ACCENT),
            Flex.row(3, smaller, bigger, hide, auto),
            height >= 320 ? Text.of(Component.translatable(K + "help")).wrap().tone(Tone.DIM) : null,
            Flex.row(3, reset, done));
        int pw = Math.min(260, width - 20);
        UiNode box = new Frame(Frame.Style.PANEL, panel).width(pw);
        Flex v = Flex.col(0, Flex.row(0, com.starhaven.client.ui.Spacer.fill(), box, com.starhaven.client.ui.Spacer.fill()));
        return v.justify(panelLow ? Flex.Align.END : Flex.Align.START);
    }

    @Override
    protected void layoutNow() {
        // the panel keeps its natural height, at the top or the bottom: the half away from the chosen element
        ui.layout(0, 4, width, height - 8);
    }

    private void toggle() {
        if (selected == null) return;
        ClientSettings.setHud(selected.id(), place(selected).withVisible(!place(selected).visible()));
    }

    private void auto() {
        if (selected == null) return;
        ClientSettings.setHud(selected.id(), place(selected).auto());
    }

    private void scale(float d) {
        if (selected == null) return;
        ClientSettings.setHud(selected.id(), place(selected).withScale(Math.round((place(selected).scale() + d) * 10) / 10f));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // no blur and no dark veil: the HUD is edited over the world as it is
        g.fill(0, 0, width, height, 0x28000000);
        Hud.Ctx c = new Hud.Ctx(minecraft, minecraft.player, font, minecraft.level == null ? 0 : minecraft.level.getGameTime(), partialTick, width, height);
        HudSlots.begin(width, height);
        rects.clear();
        for (HudElement e : HudElement.values()) {
            if (solo && e != selected) continue;
            // the text check looks at the chosen element (and the panel); the other previews may overlap it by design
            boolean check = e == selected;
            if (!check) TextAudit.suppress(true);
            int[] r;
            try {
                r = Hud.place(g, c, e, true);
            } finally {
                if (!check) TextAudit.suppress(false);
            }
            if (r == null) continue;
            rects.put(e, r);
            boolean hidden = !place(e).visible();
            if (hidden) g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0xB0202830);
            int colour = e == selected ? UiColors.CYAN : 0x90FFFFFF;
            g.renderOutline(r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, colour);
            if (hidden && r[3] >= 10) {
                Component label = Component.translatable(K + "hidden_tag");
                int lw = font.width(label);
                g.fill(r[0], r[1], r[0] + lw + 6, r[1] + 11, 0xF0102030);
                TextAudit.box(r[0], r[1], lw + 6, 11);
                ui.text(g, label, r[0] + 3, r[1] + 1, lw + 1, 10, 0xFFE9F3F6, false, Text.HAlign.START, mouseX, mouseY);
            }
        }
        if (selected != null && rects.containsKey(selected)) {
            int[] r = rects.get(selected);
            boolean low = r[1] + r[3] / 2 < height / 2;   // the element is high: the panel goes low
            if (low != panelLow && dragging == null) {
                panelLow = low;
                rebuildWidgets();
            }
        }
        if (solo) return;
        layoutNow();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);   // above the item icons the previews draw
        ui.render(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
    }

    @Nullable
    private HudElement at(double mx, double my) {
        HudElement best = null;
        long bestArea = Long.MAX_VALUE;
        for (var e : rects.entrySet()) {
            int[] r = e.getValue();
            if (mx < r[0] - 2 || mx >= r[0] + r[2] + 2 || my < r[1] - 2 || my >= r[1] + r[3] + 2) continue;
            long area = (long) r[2] * r[3];
            if (area < bestArea) {
                bestArea = area;
                best = e.getKey();
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        HudElement e = at(mx, my);
        if (e == null) return false;
        selected = e;
        ui.click();
        if (button == 1) {
            toggle();
            return true;
        }
        int[] r = rects.get(e);
        dragging = e;
        dragDx = mx - r[0];
        dragDy = my - r[1];
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(mx, my, button, dx, dy);
        int[] r = rects.get(dragging);
        if (r == null) return true;
        moveTo(dragging, mx - dragDx, my - dragDy, r);
        return true;
    }

    private void moveTo(HudElement e, double x, double y, int[] r) {
        double fx = (width - r[2]) <= 0 ? 0 : x / (width - r[2]);
        double fy = (height - r[3]) <= 0 ? 0 : y / (height - r[3]);
        ClientSettings.setHud(e.id(), place(e).at((float) fx, (float) fy));
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        HudElement e = at(mx, my);
        if (e == null) return super.mouseScrolled(mx, my, dx, dy);
        selected = e;
        scale(dy > 0 ? 0.1f : -0.1f);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (selected != null && getFocused() == null || selected != null && !(getFocused() instanceof UiButton)) {
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? 10 : 1;
            int[] r = rects.get(selected);
            switch (key) {
                case GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_DELETE -> {
                    toggle();
                    return true;
                }
                case GLFW.GLFW_KEY_A -> {
                    auto();
                    return true;
                }
                case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD -> {
                    scale(0.1f);
                    return true;
                }
                case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> {
                    scale(-0.1f);
                    return true;
                }
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN -> {
                    if (r == null) return true;
                    int dx = key == GLFW.GLFW_KEY_LEFT ? -step : key == GLFW.GLFW_KEY_RIGHT ? step : 0;
                    int dy = key == GLFW.GLFW_KEY_UP ? -step : key == GLFW.GLFW_KEY_DOWN ? step : 0;
                    moveTo(selected, r[0] + dx, r[1] + dy, r);
                    return true;
                }
                case GLFW.GLFW_KEY_N -> {
                    HudElement[] all = HudElement.values();
                    selected = all[(selected.ordinal() + 1) % all.length];
                    return true;
                }
                default -> { }
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Tests only: draw the chosen element alone (no panel), so each element's text is checked by itself. */
    public static boolean solo;

    /** For screenshots: select an element. */
    public void select(HudElement e) {
        selected = e;
    }
}

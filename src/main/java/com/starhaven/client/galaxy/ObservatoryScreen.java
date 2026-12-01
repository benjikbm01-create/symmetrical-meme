package com.starhaven.client.galaxy;

import com.starhaven.client.UiTheme;
import com.starhaven.galaxy.DeepSpaceObservatory;
import com.starhaven.galaxy.ObservatoryMenu;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Deep-Space Observatory: the targets it knows of on the left (named once the observatory can resolve them, with
 * what each needs), the selected survey on the right — calibration sample, progress, time left, a plain-language status
 * and the grid — and a button to the galaxy map.
 */
public class ObservatoryScreen extends AbstractContainerScreen<ObservatoryMenu> {

    private static final int ROW = 20, LIST_X = 8, LIST_W = 100, DETAIL_X = 114, DETAIL_W = 154;
    /** Width of the detail text beside the two sample slots. */
    private static final int TEXT_W = ObservatoryMenu.SLOT_X - DETAIL_X - 4;
    /** Texts shortened this frame: {x, y, width, full text}, shown whole in a tooltip on hover. */
    private final List<Object[]> clipped = new ArrayList<>();
    private int listScroll;

    public ObservatoryScreen(ObservatoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 276;
        imageHeight = 218;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("screen.starhaven.observatory.map"), b -> {
            // the container closes first (the observatory keeps working); the map returns to the game
            minecraft.player.closeContainer();
            GalaxyClient.open(null);
        }).bounds(leftPos + imageWidth - 76, topPos + 3, 70, 12).build());
    }

    private boolean locked(int i) {
        SurveyTarget t = SurveyTargets.byIndex(i);
        return t != null && !menu.charted(i) && !t.resolvable(minecraft.player);
    }

    private Component targetName(int i) {
        SurveyTarget t = SurveyTargets.byIndex(i);
        if (t == null) return Component.empty();
        return locked(i) ? Component.translatable("screen.starhaven.observatory.unresolved") : t.title();
    }

    private int listRows() {
        return (96 - 6) / ROW;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        clipped.clear();
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth - 76, title);
        UiTheme.display(g, x + 6, y + 20, imageWidth - 12, 110);
        g.fill(x + DETAIL_X - 3, y + 23, x + DETAIL_X - 2, y + 127, UiTheme.TEAL_DIM);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            UiTheme.slot(g, x + s.x, y + s.y);
        }
        drawList(g, x, y, mouseX, mouseY);
        drawDetail(g, x, y);
    }

    private void drawList(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("screen.starhaven.observatory.targets"), x + LIST_X + 2, y + 23, UiTheme.TEXT_DIM, false);
        List<SurveyTarget> all = SurveyTargets.all();
        SurveyTarget sel = menu.selected();
        for (int r = 0; r < listRows() && r + listScroll < all.size(); r++) {
            int i = r + listScroll;
            SurveyTarget t = all.get(i);
            int ry = y + 34 + r * ROW;
            boolean locked = locked(i);
            boolean hover = mouseX >= x + LIST_X && mouseX < x + LIST_X + LIST_W && mouseY >= ry - 1 && mouseY < ry + ROW - 1;
            if (t == sel) g.fill(x + LIST_X, ry - 1, x + LIST_X + LIST_W, ry + ROW - 2, UiTheme.SELECTION);
            else if (hover && !locked) g.fill(x + LIST_X, ry - 1, x + LIST_X + LIST_W, ry + ROW - 2, 0x22FFFFFF);
            int colour = locked ? 0xFF46525E : 0xFF000000 | Planets.starById(t.star()).map(Planets.Star::colour).orElse(0xFFFFFF);
            UiTheme.disc(g, x + LIST_X + 5, ry + 4, 2, colour);
            if (!locked) UiTheme.disc(g, x + LIST_X + 5, ry + 4, 1, 0xFFFFFFFF);
            fitTip(g, targetName(i).getString(), x + LIST_X + 12, ry, LIST_W - 14, locked ? UiTheme.TEXT_DIM : UiTheme.TEXT);
            Component state;
            int stateColour;
            if (menu.charted(i)) {
                state = Component.translatable("screen.starhaven.observatory.state.charted");
                stateColour = UiTheme.GO;
            } else if (locked) {
                state = Component.translatable("screen.starhaven.observatory.state.locked");
                stateColour = 0xFF5C6B78;
            } else if (menu.started(i)) {
                state = Component.translatable("screen.starhaven.observatory.state.started");
                stateColour = UiTheme.CYAN;
            } else {
                state = Component.translatable("screen.starhaven.observatory.state.ready");
                stateColour = UiTheme.TEAL;
            }
            fitTip(g, state.getString(), x + LIST_X + 12, ry + 9, LIST_W - 14, stateColour);
        }
        if (all.size() > listRows()) {
            g.drawString(font, (listScroll + listRows()) + "/" + all.size(), x + LIST_X + 2, y + 118, UiTheme.TEXT_DIM, false);
        }
    }

    private void drawDetail(GuiGraphics g, int x, int y) {
        int dx = x + DETAIL_X, w = DETAIL_W;
        SurveyTarget t = menu.selected();
        int statusIndex = Math.max(0, Math.min(DeepSpaceObservatory.STATUSES.length - 1, menu.data(2)));
        String status = DeepSpaceObservatory.STATUSES[statusIndex];
        if (t == null) {
            UiTheme.paragraph(g, font, Component.translatable("screen.starhaven.observatory.pick"), dx, y + 24, TEXT_W, UiTheme.TEXT_DIM);
            if (!status.equals("idle")) {
                fitTip(g, Component.translatable("status.starhaven.deep_space_observatory." + status, "", 0).getString(), dx, y + 102, w, UiTheme.ORANGE);
            }
        } else {
            int i = SurveyTargets.indexOf(t);
            fitTip(g, t.title().getString(), dx, y + 24, w, UiTheme.CYAN);
            Planets.Star star = Planets.starById(t.star()).orElse(Planets.SOL);
            fitTip(g, Component.translatable("screen.starhaven.observatory.distance", String.format("%.0f", Planets.SOL.lightYearsTo(star))).getString(),
                dx, y + 34, w, UiTheme.TEXT_DIM);
            if (menu.calibrated(i)) {
                fitTip(g, Component.translatable("screen.starhaven.observatory.sample_done").getString(), dx, y + 46, TEXT_W, UiTheme.GO);
                UiTheme.paragraph(g, font, Component.translatable("screen.starhaven.observatory.sample_spent"), dx, y + 56, TEXT_W, UiTheme.TEXT_DIM);
            } else {
                fitTip(g, Component.translatable("screen.starhaven.observatory.sample").getString(), dx, y + 46, TEXT_W, UiTheme.ORANGE);
                for (int k = 0; k < t.calibration().size(); k++) {
                    SurveyTarget.Part p = t.calibration().get(k);
                    fitTip(g, Component.empty().append(p.count() + "× ").append(p.get().getDescription()).getString(), dx, y + 56 + k * 10, TEXT_W, UiTheme.TEXT);
                }
                // ghost icons of what goes in the empty sample slots
                for (int k = 0; k < Math.min(2, t.calibration().size()); k++) {
                    if (!menu.sample(k).isEmpty()) continue;
                    int sx = x + ObservatoryMenu.SLOT_X + k * 20, sy = y + ObservatoryMenu.SLOT_Y;
                    g.renderFakeItem(new ItemStack(t.calibration().get(k).get()), sx, sy);
                    g.fill(sx, sy, sx + 16, sy + 16, 0xA00C1823);
                }
            }
            double fill = menu.data(0) / 1000.0;
            UiTheme.bar(g, dx, y + 79, w, 8, fill, menu.charted(i) ? UiTheme.GO : UiTheme.TEAL);
            Component progress = menu.charted(i) ? Component.translatable("screen.starhaven.observatory.complete")
                : Component.translatable("screen.starhaven.observatory.progress", menu.data(0) / 10,
                    com.starhaven.space.Travel.duration(menu.data(1) * 20));
            fitTip(g, progress.getString(), dx, y + 90, w, UiTheme.TEXT);
            Component line = Component.translatable("status.starhaven.deep_space_observatory." + status, t.title(), menu.data(0) / 10);
            boolean ok = status.equals("working") || status.equals("charted");
            fitTip(g, line.getString(), dx, y + 102, w, ok ? UiTheme.GO : UiTheme.ORANGE);
        }
        fitTip(g, Component.translatable("screen.starhaven.observatory.grid", menu.data(3), menu.data(4)).getString(), dx, y + 116, w, UiTheme.TEXT_DIM);
    }

    /** Draws text shortened to the width; when shortened, hovering shows all of it. */
    private void fitTip(GuiGraphics g, String text, int x, int y, int width, int color) {
        String shown = UiTheme.fit(font, text, width);
        g.drawString(font, shown, x, y, color, false);
        if (!shown.equals(text)) clipped.add(new Object[]{x, y, width, text});
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = leftPos, y = topPos;
        if (mx >= x + LIST_X && mx < x + LIST_X + LIST_W && my >= y + 33) {
            int r = (int) ((my - (y + 33)) / ROW);
            int i = r + listScroll;
            if (r >= 0 && r < listRows() && i < SurveyTargets.all().size()) {
                if (!locked(i)) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                    minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, SurveyTargets.all().size() - listRows());
        if (mx < leftPos + DETAIL_X && my < topPos + 130) {
            listScroll = Math.max(0, Math.min(max, listScroll - (int) Math.signum(dy)));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        // a locked target explains what it needs; a shortened text shows in full
        int x = leftPos, y = topPos;
        if (mouseX >= x + LIST_X && mouseX < x + LIST_X + LIST_W && mouseY >= y + 33 && mouseY < y + 33 + listRows() * ROW) {
            int i = (mouseY - (y + 33)) / ROW + listScroll;
            SurveyTarget t = SurveyTargets.byIndex(i);
            if (t != null) {
                List<Component> tip = new ArrayList<>();
                tip.add(targetName(i));
                if (locked(i)) tip.add(Component.translatable("screen.starhaven.observatory.needs", Component.translatable(t.needsKey())));
                else if (menu.charted(i)) tip.add(Component.translatable("screen.starhaven.observatory.tip_charted"));
                else tip.add(Component.translatable("screen.starhaven.observatory.tip_pick"));
                List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
                for (Component c : tip) lines.addAll(font.split(c, 200));
                g.renderTooltip(font, lines, mouseX, mouseY);
                return;
            }
        }
        for (Object[] c : clipped) {
            int cx = (int) c[0], cy = (int) c[1], w = (int) c[2];
            if (mouseX >= cx && mouseX < cx + w && mouseY >= cy - 1 && mouseY < cy + 9) {
                g.renderTooltip(font, font.split(Component.literal((String) c[3]), 200), mouseX, mouseY);
                break;
            }
        }
    }
}

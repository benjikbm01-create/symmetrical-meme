package com.starhaven.client.galaxy;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.galaxy.DeepSpaceObservatory;
import com.starhaven.galaxy.ObservatoryMenu;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Deep-Space Observatory (Stage 7): the targets it knows of (named once it can resolve them, a lock and what each
 * needs otherwise), the selected survey as a picture of the telescope's field with the target and a progress ring, the
 * calibration samples with their items shown in the empty slots, progress and time left, the status in words and the
 * grid, and the galaxy map. Same menu, buttons and slots as before.
 */
public class ObservatoryScreen extends UiMenuScreen<ObservatoryMenu> {

    private static final String K = "screen.starhaven.ui.observatory.";

    public ObservatoryScreen(ObservatoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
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

    private String status() {
        int i = Math.max(0, Math.min(DeepSpaceObservatory.STATUSES.length - 1, menu.data(2)));
        return DeepSpaceObservatory.STATUSES[i];
    }

    private Tone statusTone() {
        return switch (status()) {
            case "working", "charted" -> Tone.GOOD;
            case "no_power" -> Tone.BAD;
            case "idle" -> Tone.DIM;
            default -> Tone.WARN;
        };
    }

    private Component stateWord(int i) {
        return Component.translatable("screen.starhaven.observatory.state." + (menu.charted(i) ? "charted" : locked(i) ? "locked"
            : menu.started(i) ? "started" : "ready"));
    }

    private Component statusLine() {
        SurveyTarget t = menu.selected();
        if (t == null) return status().equals("idle") ? Component.translatable("status.starhaven.deep_space_observatory.idle", "", 0)
            : Component.translatable("status.starhaven.deep_space_observatory." + status(), "", 0);
        return Component.translatable("status.starhaven.deep_space_observatory." + status(), t.title(), menu.data(0) / 10);
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = Parts.titleBar(this.title, null,
            new Chip(() -> Component.translatable(K + "chip." + status()), () -> statusTone() == Tone.GOOD ? "check" : status().equals("no_power") ? "bolt" : "star",
                this::statusTone),
            new UiButton(() -> Component.translatable("screen.starhaven.observatory.map"), () -> {
                // the container closes first (the observatory keeps working); the map returns to the game
                minecraft.player.closeContainer();
                GalaxyClient.open(null);
            }).kind(UiButton.Kind.LIGHT).icon("map").id("map"));

        List<SurveyTarget> all = SurveyTargets.all();
        ListView<SurveyTarget> list = new ListView<>(() -> all, 20, this::paintTarget, t -> {
            int i = SurveyTargets.indexOf(t);
            return Component.translatable(K + "row_says", targetName(i), stateWord(i));
        }).selection(menu::selected, t -> {
            int i = SurveyTargets.indexOf(t);
            if (!locked(i)) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
        });
        list.id("targets");
        list.tooltip(() -> null);
        UiNode left = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            Text.of(Component.translatable("screen.starhaven.observatory.targets")).tone(Tone.ACCENT), list.grow(1))).grow(2).min(110, 0);

        builtFor = menu.selected();
        UiNode field = new Paint(90, 60, this::paintField).says(this::statusLine).grow(1).min(60, 40);
        UiNode detail = new Frame(Frame.Style.DISPLAY, new com.starhaven.client.ui.ScrollBox(3,
            Text.of(() -> menu.selected() == null ? Component.translatable(K + "none") : menu.selected().title()).tone(Tone.ACCENT),
            Text.of(() -> menu.selected() == null ? Component.translatable("screen.starhaven.observatory.pick")
                : Component.translatable("screen.starhaven.observatory.distance", String.format("%.0f",
                    Planets.SOL.lightYearsTo(Planets.starById(menu.selected().star()).orElse(Planets.SOL))))).tone(Tone.DIM).wrap().lines(2),
            Flex.row(6, field, calibration()),
            new Bar(() -> menu.data(0) / 1000.0, () -> menu.selected() != null && menu.charted(SurveyTargets.indexOf(menu.selected())) ? UiColors.good() : UiColors.TEAL)
                .says(this::progressText),
            Text.of(this::progressText).wrap().lines(2),
            Flex.row(4, new Icon(() -> statusTone() == Tone.GOOD ? "check" : "warning", () -> statusTone().fill()).align(Flex.Align.START),
                Text.of(this::statusLine).wrap().tone(this::statusTone).grow(1)),
            Flex.row(4, Icon.of("bolt", UiColors.ORANGE).align(Flex.Align.CENTER),
                Text.of(() -> Component.translatable("screen.starhaven.observatory.grid", menu.data(3), menu.data(4))).tone(Tone.DIM).grow(1))).id("detail"))
            .grow(3);

        UiNode inventory = Flex.row(6,
            Text.of(Component.translatable("screen.starhaven.ui.oxygen.inventory")).tone(Tone.DIM).align(Flex.Align.START),
            SlotGrid.inventory(slots(2, 38)));
        Flex body = Flex.col(compact ? 4 : 5, title, Flex.row(5, left, detail).grow(1), new Seam(),
            Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));
        return new Frame(Frame.Style.PANEL, body);
    }

    /** The survey the layout was built for (its calibration rows depend on it). */
    private SurveyTarget builtFor;

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.selected() != builtFor) rebuildWidgets();
    }

    private Component progressText() {
        SurveyTarget t = menu.selected();
        if (t == null) return Component.empty();
        return menu.charted(SurveyTargets.indexOf(t)) ? Component.translatable("screen.starhaven.observatory.complete")
            : Component.translatable("screen.starhaven.observatory.progress", menu.data(0) / 10,
                com.starhaven.space.Travel.duration(menu.data(1) * 20));
    }

    /** The two sample slots (what goes in them shown faded) and what the survey needs. */
    private UiNode calibration() {
        Flex col = Flex.col(2);
        col.add(Text.of(() -> {
            SurveyTarget t = menu.selected();
            if (t == null) return Component.translatable(K + "samples");
            return menu.calibrated(SurveyTargets.indexOf(t)) ? Component.translatable("screen.starhaven.observatory.sample_done")
                : Component.translatable("screen.starhaven.observatory.sample");
        }).tone(() -> {
            SurveyTarget t = menu.selected();
            return t != null && menu.calibrated(SurveyTargets.indexOf(t)) ? Tone.GOOD : Tone.WARN;
        }).lines(2));
        col.add(new SlotGrid(slots(0, 2), 2, 0).ghost(i -> {
            SurveyTarget t = menu.selected();
            if (t == null || menu.calibrated(SurveyTargets.indexOf(t)) || i >= t.calibration().size()) return ItemStack.EMPTY;
            return new ItemStack(t.calibration().get(i).get());
        }).align(Flex.Align.START));
        SurveyTarget sel = menu.selected();
        int parts = sel == null ? 0 : menu.calibrated(SurveyTargets.indexOf(sel)) ? 1 : sel.calibration().size();
        for (int k = 0; k < parts; k++) {
            int part = k;
            col.add(Flex.row(3,
                new ItemIcon(() -> {
                    SurveyTarget t = menu.selected();
                    if (t == null || menu.calibrated(SurveyTargets.indexOf(t)) || part >= t.calibration().size()) return ItemStack.EMPTY;
                    return new ItemStack(t.calibration().get(part).get());
                }).size(16, 16),
                Text.of(() -> {
                    SurveyTarget t = menu.selected();
                    if (t == null || part >= t.calibration().size()) return Component.empty();
                    if (menu.calibrated(SurveyTargets.indexOf(t))) return part == 0 ? Component.translatable("screen.starhaven.observatory.sample_spent") : Component.empty();
                    SurveyTarget.Part p = t.calibration().get(part);
                    return Component.translatable(K + "part", p.count(), p.get().getDescription());
                }).wrap().lines(2).grow(1).align(Flex.Align.CENTER)));
        }
        return col.grow(1).min(90, 0);
    }

    private void paintTarget(Ui ui, GuiGraphics g, SurveyTarget t, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        int i = SurveyTargets.indexOf(t);
        boolean locked = locked(i);
        int colour = locked ? 0xFF46525E : 0xFF000000 | Planets.starById(t.star()).map(Planets.Star::colour).orElse(0xFFFFFF);
        Dial.disc(g, x + 4, y + 6, 2, colour);
        if (locked) Ui.icon(g, "lock", x, y + 10, 0xFF92A9B8);
        else Dial.disc(g, x + 4, y + 6, 1, 0xFFFFFFFF);
        ui.text(g, targetName(i), x + 11, y, Math.max(0, w - 12), Ui.LINE, (locked ? Tone.DIM : Tone.NORMAL).on(UiColors.Surface.DARK), true,
            Text.HAlign.START, mx, my);
        Tone st = menu.charted(i) ? Tone.GOOD : locked ? Tone.DIM : menu.started(i) ? Tone.ACCENT : Tone.NORMAL;
        ui.text(g, stateWord(i), x + 11, y + 10, Math.max(0, w - 12), Ui.LINE, st.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        if (hov && locked) ui.tooltip(List.of(targetName(i), Component.translatable("screen.starhaven.observatory.needs", Component.translatable(t.needsKey()))), mx, my);
        else if (hov) ui.tooltip(List.of(targetName(i), Component.translatable(menu.charted(i) ? "screen.starhaven.observatory.tip_charted"
            : "screen.starhaven.observatory.tip_pick")), mx, my);
    }

    /** The telescope's field: faint stars, the target (its own colour), cross hairs and a ring that closes as the survey runs. */
    private void paintField(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        g.fill(x, y, x + w, y + h, 0xFF050A10);
        for (int i = 0; i < 30; i++) g.fill(x + (i * 53) % Math.max(1, w), y + (i * 31) % Math.max(1, h), x + (i * 53) % Math.max(1, w) + 1,
            y + (i * 31) % Math.max(1, h) + 1, i % 4 == 0 ? 0xFF9FB4C8 : 0xFF3A4A5A);
        int cx = x + w / 2, cy = y + h / 2, r = Math.max(6, Math.min(w, h) / 2 - 4);
        SurveyTarget t = menu.selected();
        int colour = t == null ? 0xFF46525E : 0xFF000000 | Planets.starById(t.star()).map(Planets.Star::colour).orElse(0xFFFFFF);
        Dial.disc(g, cx, cy, Math.max(2, r / 5), UiColors.mix(colour, 0xFF000000, 0.6f));
        Dial.disc(g, cx, cy, Math.max(1, r / 9), colour);
        g.fill(cx - r, cy, cx - r / 3, cy + 1, 0xFF2FC4B6);
        g.fill(cx + r / 3, cy, cx + r, cy + 1, 0xFF2FC4B6);
        g.fill(cx, cy - r, cx + 1, cy - r / 3, 0xFF2FC4B6);
        g.fill(cx, cy + r / 3, cx + 1, cy + r, 0xFF2FC4B6);
        double f = Math.max(0, Math.min(1, menu.data(0) / 1000.0));
        int steps = Math.max(24, r * 4);
        for (int k = 0; k < steps; k++) {
            double a = -Math.PI / 2 + 2 * Math.PI * k / steps;
            int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 1, py + 1, k / (double) steps <= f ? UiColors.good() : 0xFF1E2E3E);
        }
    }
}

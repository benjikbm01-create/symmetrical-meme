package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextView;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiPanelScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import com.starhaven.space.Upgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shipyard Console (Stage 7), three tabs. <b>Build</b>: the spacecraft you can construct here as a list (ready ✓ / not
 * ready ✗), the chosen one drawn from the side with what it is for, the research and orbit it needs as a checklist and
 * every part as have/need with ✓/✗; name it and Build (the reason it cannot be built as a tooltip). <b>Docked ship</b>:
 * the ship at this dock, its upgrade slots (Remove), the modules you carry (Install, or why not), hull and the overhaul
 * with its cost. <b>Engines</b>: every engine for the docked ship's class with real example journeys. Same panel data
 * and actions as before.
 */
public class ShipyardScreen extends UiPanelScreen {

    private static final String K = "screen.starhaven.ui.shipyard.";

    private enum Tab { BUILD, SHIP, ENGINES }

    private static Tab tab = Tab.BUILD;
    /** 0 = the ship as fitted, 1.. = one engine. */
    private static int engineSel;
    private int selected;
    private String typedName = "";

    public ShipyardScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.shipyard_console"), Panels.SHIPYARD, data);
        if (data.contains("ship") && data.getList("blueprints", Tag.TAG_COMPOUND).isEmpty() && tab == Tab.BUILD) tab = Tab.SHIP;
    }

    /** For screenshots and tests: open on the Engines tab with this row selected (0 = the ship as fitted). */
    public static void showEngines(int row) {
        tab = Tab.ENGINES;
        engineSel = row;
    }

    /** For screenshots and tests: open on a tab ("build", "ship" or "engines"). */
    public static void showTab(String name) {
        tab = Tab.valueOf(name.toUpperCase(Locale.ROOT));
    }

    private ListTag blueprints() {
        return data.getList("blueprints", Tag.TAG_COMPOUND);
    }

    private void show(Tab t) {
        tab = t;
        rebuildWidgets();
    }

    @Override
    protected UiNode build(Ui ui) {
        String dock = data.getString("dock");
        UiNode title = Parts.titleBar(this.title, () -> dock.isEmpty() ? Component.translatable("shipyard.starhaven.no_dock")
            : Component.translatable("shipyard.starhaven.dock", dock));
        Flex tabs = Flex.row(3,
            tabButton(Tab.BUILD, "shipyard.starhaven.tab_build", "plus"),
            tabButton(Tab.SHIP, "shipyard.starhaven.tab_ship", "ship"),
            tabButton(Tab.ENGINES, "propulsion.starhaven.tab_engines", "flame"));
        if (dock.isEmpty()) tabs.add(Flex.row(3, Icon.of("warning", UiColors.warn()).align(Flex.Align.CENTER),
            Text.of(Component.translatable("shipyard.starhaven.no_dock")).tone(Tone.WARN).grow(1).align(Flex.Align.CENTER)).grow(1));
        UiNode body = switch (tab) {
            case BUILD -> buildTab(ui);
            case SHIP -> shipTab(ui);
            case ENGINES -> enginesTab(ui);
        };
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, tabs, body.grow(1)));
    }

    private UiButton tabButton(Tab t, String key, String icon) {
        return new UiButton(() -> Component.translatable(key), () -> show(t)).kind(UiButton.Kind.TAB).icon(icon)
            .selectedWhen(() -> tab == t).id("tab_" + t.name().toLowerCase(Locale.ROOT));
    }

    private static UiNode none(Component text) {
        return new Frame(Frame.Style.DISPLAY, Flex.row(4, Icon.of("info", UiColors.TEAL).align(Flex.Align.START), Text.of(text).wrap().tone(Tone.DIM).grow(1)));
    }

    // ------------------------------------------------------------------ build

    private UiNode buildTab(Ui ui) {
        ListTag bps = blueprints();
        if (bps.isEmpty()) return none(Component.translatable(K + "no_blueprints"));
        selected = Math.max(0, Math.min(selected, bps.size() - 1));
        List<CompoundTag> list = new ArrayList<>();
        for (Tag t : bps) list.add((CompoundTag) t);
        ListView<CompoundTag> view = new ListView<>(() -> list, 30, this::paintBlueprint,
            bp -> Component.translatable(K + "row_says", Component.translatable("ship.starhaven." + bp.getString("class")),
                Component.translatable(bp.contains("problem") ? "shipyard.starhaven.not_ready" : "shipyard.starhaven.ready")))
            .selection(() -> list.get(selected), bp -> {
                selected = list.indexOf(bp);
                rebuildWidgets();
            });
        view.id("blueprints");
        CompoundTag bp = list.get(selected);
        String cls = bp.getString("class");
        boolean ok = !bp.contains("problem");

        ScrollBox detail = new ScrollBox(3);
        detail.add(Flex.row(6, new Paint(70, 34, (u, g, x, y, w, h, mx, my, pt) -> CraftPictures.ship(g, x, y, w, h, 1, 1)).align(Flex.Align.CENTER),
            Flex.col(2, Text.of(Component.translatable("ship.starhaven." + cls)).tone(Tone.ACCENT),
                Text.of(Component.translatable("ship.starhaven." + cls + ".role")).tone(Tone.DIM).wrap()).grow(1)));
        detail.add(Text.of(Component.translatable("ship.starhaven." + cls + ".desc")).wrap());
        detail.add(Parts.check(() -> bp.getBoolean("researched"), () -> Component.translatable("shipyard.starhaven.requires",
            Component.translatable("research.starhaven." + bp.getString("research")))));
        if (bp.getBoolean("orbitOnly")) detail.add(Parts.check(() -> data.getBoolean("orbit"), () -> Component.translatable("shipyard.starhaven.orbit_note")));
        detail.add(Text.of(Component.translatable(K + "parts")).tone(Tone.DIM));
        for (Tag t : bp.getList("parts", Tag.TAG_COMPOUND)) detail.add(partRow((CompoundTag) t));
        if (bp.contains("problem")) detail.add(Flex.row(4, Icon.of("cross", UiColors.bad()).align(Flex.Align.START),
            Text.of(text(bp.getString("problem"))).wrap().tone(Tone.BAD).grow(1)));
        detail.id("detail");

        UiTextField name = new UiTextField(ui, Component.translatable("shipyard.starhaven.ship_name"), typedName, 24).onChange(v -> typedName = v)
            .hint(Component.translatable("shipyard.starhaven.ship_name"));
        name.id("ship_name");
        UiButton build = new UiButton(() -> Component.translatable("shipyard.starhaven.build"), () -> act("build", cls + "|" + name.value()))
            .icon("gear").enabledWhen(() -> ok).id("build");
        build.tooltip(() -> ok ? null : text(bp.getString("problem")));
        UiNode right = new Frame(Frame.Style.DISPLAY, Flex.col(4, detail.grow(1),
            Flex.row(4, Text.of(Component.translatable("shipyard.starhaven.ship_name")).tone(Tone.DIM).align(Flex.Align.CENTER), name.grow(1), build)));
        UiNode left = new Frame(Frame.Style.DISPLAY, view.grow(1));
        return Flex.row(5, left.grow(2).min(110, 0), right.grow(3));
    }

    private void paintBlueprint(Ui ui, GuiGraphics g, CompoundTag bp, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        boolean ok = !bp.contains("problem");
        ui.text(g, Component.translatable("ship.starhaven." + bp.getString("class")), x, y + 1, Math.max(0, w - 12), Ui.LINE,
            UiColors.Tone.ACCENT.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        ui.text(g, Component.translatable(ok ? "shipyard.starhaven.ready" : "shipyard.starhaven.not_ready"), x + 10, y + 11, Math.max(0, w - 12),
            Ui.LINE, (ok ? Tone.GOOD : Tone.WARN).on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        Ui.icon(g, ok ? "check" : "cross", x, y + 12, ok ? UiColors.good() : UiColors.warn());
        ui.text(g, Component.translatable("ship.starhaven." + bp.getString("class") + ".role"), x, y + 20, Math.max(0, w - 2), Ui.LINE,
            UiColors.Tone.DIM.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
    }

    /** "icon  Name   have / need ✓" */
    private UiNode partRow(CompoundTag part) {
        Item item = item(part.getString("item"));
        int have = part.getInt("have"), need = part.getInt("need");
        boolean ok = minecraft.player.getAbilities().instabuild || have >= need;
        return Flex.row(4, new ItemIcon(() -> new ItemStack(item)).align(Flex.Align.CENTER),
            Text.of(item.getDescription()).grow(1).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "have_need", Math.min(have, 999), need)).tone(ok ? Tone.GOOD : Tone.BAD).align(Flex.Align.CENTER),
            Icon.of(ok ? "check" : "cross", ok ? UiColors.good() : UiColors.warn())
                .says(() -> Component.translatable(ok ? "narration.starhaven.ui.ok" : "narration.starhaven.ui.missing")).align(Flex.Align.CENTER));
    }

    // ------------------------------------------------------------------ docked ship

    private UiNode shipTab(Ui ui) {
        if (!data.contains("ship")) return none(Component.translatable("shipyard.starhaven.no_ship_help"));
        CompoundTag s = data.getCompound("ship");
        ShipClass cls = ShipClass.valueOf(s.getString("class").toUpperCase(Locale.ROOT));
        int fuel = s.getInt("fuel"), cap = Math.max(1, s.getInt("capacity")), cond = s.getInt("condition");
        int labelW = Parts.widest(ui, Component.translatable(K + "fuel"), Component.translatable(K + "hull"));
        ScrollBox left = new ScrollBox(3);
        left.add(Flex.row(6, new Paint(80, 36, (u, g, x, y, w, h, mx, my, pt) -> CraftPictures.ship(g, x, y, w, h, fuel / (double) cap, cond / 100.0))
                .align(Flex.Align.CENTER),
            Text.of(Component.literal(s.getString("name") + " · ").append(Component.translatable("ship.starhaven." + s.getString("class"))))
                .tone(Tone.ACCENT).wrap().grow(1).align(Flex.Align.CENTER)));
        left.add(Parts.gaugeRow("fuel", UiColors.ORANGE, Component.translatable(K + "fuel"), labelW,
            new Bar(() -> fuel / (double) cap, () -> UiColors.ORANGE).says(() -> Component.translatable("dock.starhaven.ship_fuel", fuel, cap)),
            () -> Component.translatable(K + "amount", fuel, cap), "99,999 / 99,999"));
        left.add(Parts.gaugeRow("hull", cond < 40 ? UiColors.warn() : UiColors.good(), Component.translatable(K + "hull"), labelW,
            new Bar(() -> cond / 100.0, () -> cond < 40 ? UiColors.warn() : UiColors.good()).says(() -> Component.translatable("dock.starhaven.ship_hull", cond)),
            () -> Component.translatable(K + "percent", cond), "99,999 / 99,999"));
        ListTag installed = s.getList("upgrades", Tag.TAG_STRING);
        left.add(Text.of(Component.translatable("shipyard.starhaven.slots", installed.size())).tone(Tone.DIM));
        for (int i = 0; i < installed.size(); i++) {
            int slot = i;
            String id = installed.getString(i);
            if (id.isEmpty()) {
                left.add(Flex.row(4, Icon.of("plus", 0xFF92A9B8).align(Flex.Align.CENTER),
                    Text.of(Component.translatable("shipyard.starhaven.slot_empty")).tone(Tone.DIM).grow(1).align(Flex.Align.CENTER)));
                continue;
            }
            Upgrade u = Upgrade.valueOf(id.toUpperCase(Locale.ROOT));
            left.add(Flex.row(4, new ItemIcon(() -> new ItemStack(u.item())).align(Flex.Align.CENTER),
                Text.of(u.effect()).tone(Tone.GOOD).lines(2).grow(1).align(Flex.Align.CENTER).tooltip(() -> upgradeTip(u, cls)),
                new UiButton(() -> Component.translatable("shipyard.starhaven.remove"), () -> act("remove", Integer.toString(slot)))
                    .kind(UiButton.Kind.LIGHT).id("remove_" + slot)));
        }
        ListTag cost = s.getList("overhaul", Tag.TAG_COMPOUND);
        if (!cost.isEmpty()) {
            left.add(Text.of(Component.translatable("shipyard.starhaven.overhaul_cost")).tone(Tone.DIM));
            for (Tag t : cost) left.add(partRow((CompoundTag) t));
        }
        UiButton overhaul = new UiButton(() -> Component.translatable("shipyard.starhaven.overhaul"), () -> act("overhaul", "")).icon("hull")
            .enabledWhen(() -> cond < 100).id("overhaul");
        overhaul.tooltip(() -> cond < 100 ? null : Component.translatable(K + "why_hull_full"));
        left.add(Flex.row(0, com.starhaven.client.ui.Spacer.fill(), overhaul));
        left.id("ship");

        ScrollBox modules = new ScrollBox(2);
        ListTag avail = s.getList("available", Tag.TAG_COMPOUND);
        if (avail.isEmpty()) modules.add(Text.of(Component.translatable(K + "no_modules")).tone(Tone.DIM).wrap());
        for (Tag t : avail) {
            CompoundTag a = (CompoundTag) t;
            Upgrade up = Upgrade.valueOf(a.getString("id").toUpperCase(Locale.ROOT));
            int have = a.getInt("have");
            boolean fitted = installed.contains(StringTag.valueOf(a.getString("id")));
            boolean can = have > 0 && !fitted;
            UiButton install = new UiButton(() -> Component.translatable("shipyard.starhaven.install"), () -> act("install", a.getString("id")))
                .icon("plus").enabledWhen(() -> can).id("install_" + a.getString("id"));
            install.tooltip(() -> can ? null : Component.translatable(fitted ? K + "why_fitted" : K + "why_none_carried"));
            modules.add(Flex.row(4,
                new ItemIcon(() -> new ItemStack(up.item(), Math.max(1, have))).align(Flex.Align.CENTER),
                Text.of(Component.translatable(K + "carried", have)).tone(have > 0 ? Tone.ACCENT : Tone.DIM).align(Flex.Align.CENTER),
                Text.of(up.effect()).tone(have > 0 ? Tone.NORMAL : Tone.DIM).lines(2).grow(1).align(Flex.Align.CENTER).tooltip(() -> upgradeTip(up, cls)),
                install));
        }
        modules.id("modules");
        UiNode right = new Frame(Frame.Style.DISPLAY, Flex.col(3, Text.of(Component.translatable("shipyard.starhaven.modules")).tone(Tone.ACCENT), modules.grow(1)));
        return Flex.row(5, new Frame(Frame.Style.DISPLAY, left).grow(1), right.grow(1));
    }

    private Component upgradeTip(Upgrade u, ShipClass cls) {
        net.minecraft.network.chat.MutableComponent c = Component.empty().append(new ItemStack(u.item()).getHoverName()).append(": ").append(u.effect());
        if (!u.fits(cls)) c.append("\n").append(Component.translatable("shipyard.starhaven.does_not_fit"));
        return c;
    }

    // ------------------------------------------------------------------ engines (Stage 6D)

    private ListTag engineList() {
        return data.getCompound("ship").getCompound("propulsion").getList("engines", Tag.TAG_COMPOUND);
    }

    private UiNode enginesTab(Ui ui) {
        if (!data.contains("ship")) return none(Component.translatable("propulsion.starhaven.no_ship"));
        CompoundTag ship = data.getCompound("ship");
        ListTag engines = engineList();
        engineSel = Math.max(0, Math.min(engineSel, engines.size()));
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i <= engines.size(); i++) rows.add(i);
        ListView<Integer> list = new ListView<>(() -> rows, 20, this::paintEngine, i -> engineName(i))
            .selection(() -> engineSel, i -> {
                engineSel = i;
                rebuildWidgets();
            });
        list.id("engines");
        TextView sheet = new TextView(() -> {
            List<TextView.Para> ps = new ArrayList<>();
            if (engineSel == 0) ps.add(TextView.Para.of(Component.literal(ship.getString("name") + " · ")
                .append(Component.translatable("ship.starhaven." + ship.getString("class"))), Tone.ACCENT));
            ListTag lines = engineSel == 0 ? ship.getCompound("propulsion").getList("fitted", Tag.TAG_COMPOUND)
                : engines.getCompound(engineSel - 1).getList("lines", Tag.TAG_COMPOUND);
            for (Tag t : lines) {
                CompoundTag l = (CompoundTag) t;
                ps.add(TextView.Para.coloured(text(l.getString("t")), l.getInt("c")).gap(2));
            }
            if (engineSel == 0) ps.add(TextView.Para.of(Component.translatable("propulsion.starhaven.pick_engine"), Tone.DIM).gap(4));
            return ps;
        });
        sheet.id("sheet");
        return Flex.row(5, new Frame(Frame.Style.DISPLAY, list.grow(1)).grow(2).min(120, 0), new Frame(Frame.Style.DISPLAY, sheet.grow(1)).grow(3));
    }

    private Component engineName(int i) {
        if (i == 0) return Component.translatable("propulsion.starhaven.this_ship");
        return text(engineList().getCompound(i - 1).getString("name"));
    }

    private void paintEngine(Ui ui, GuiGraphics g, Integer i, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        if (i == 0) {
            Ui.icon(g, "ship", x + 4, y + 6, UiColors.CYAN);
            ui.text(g, engineName(0), x + 20, y + 5, Math.max(0, w - 20), Ui.LINE, Tone.ACCENT.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
            return;
        }
        CompoundTag e = engineList().getCompound(i - 1);
        String item = e.getString("item");
        if (!item.isEmpty()) g.renderItem(new ItemStack(item(item)), x, y + 2);
        else Ui.icon(g, "flame", x + 4, y + 6, 0xFFB7C2CC);
        boolean fits = e.getBoolean("fits"), installed = e.getBoolean("installed"), carried = e.getInt("have") > 0;
        Tone t = !fits ? Tone.WARN : installed ? Tone.GOOD : carried ? Tone.ACCENT : Tone.DIM;
        String icon = !fits ? "cross" : installed ? "check" : carried ? "plus" : "minus";
        ui.text(g, engineName(i), x + 20, y + 5, Math.max(0, w - 32), Ui.LINE, t.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        Ui.icon(g, icon, x + w - 9, y + 6, t.fill());
        if (hov) ui.tooltip(List.of(engineName(i), Component.translatable(!fits ? K + "engine_no_fit" : installed ? K + "engine_installed"
            : carried ? K + "engine_carried" : K + "engine_not_carried")), mx, my);
    }
}

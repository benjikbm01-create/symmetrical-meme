package com.starhaven.client.screen;

import com.starhaven.Starhaven;
import com.starhaven.client.galaxy.GalaxyMapScreen;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.network.ModNetwork;
import com.starhaven.space.Panels;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The navigation computer (Stage 7): one full-screen console with three tabs. <b>Sol</b>: the map of Earth, the Moon
 * and Mars (or the whole solar system) with every reachable place marked, the destinations of the chosen place, and the
 * journey in detail — time, distance, fuel now / cost / after (a bar with the "after" mark), the environment, a
 * checklist of what the launch needs and why a destination is out of reach; Launch commits. <b>Galaxy</b> and
 * <b>Plan</b>: the galaxy map in planning mode for this ship (its real times and fuel to every known place, and a route
 * plan of up to five stops) — the same map the separate planner showed, now part of the console; "Go" brings the place
 * back to the Sol tab. The server's data and validation are unchanged (the same panel and actions).
 */
public class NavigationScreen extends UiScreen implements PanelView {

    private static final String K = "screen.starhaven.ui.nav.";
    private static final ResourceLocation ICON_EARTH = Starhaven.id("textures/gui/nav_earth.png");
    private static final ResourceLocation ICON_MOON = Starhaven.id("textures/gui/nav_moon.png");
    private static final ResourceLocation ICON_MARS = Starhaven.id("textures/gui/nav_mars.png");
    private static final ResourceLocation ICON_STATION = Starhaven.id("textures/gui/nav_station.png");
    private static final String[] BODIES = {"earth", "moon", "mars"};
    /** The map's design space; it is scaled to fit the map box. */
    private static final int DESIGN_W = 184, DESIGN_H = 168;

    public enum Tab { SOL, GALAXY, PLAN }

    private CompoundTag data;
    private String focus;
    private String chosen = "";
    /** The map shows the whole solar system (true) or the Earth–Moon–Mars neighbourhood (false). */
    private boolean solar;
    private Tab tab = Tab.SOL;
    @Nullable private GalaxyMapScreen galaxy;

    public NavigationScreen(CompoundTag data) {
        super(Component.translatable("screen.starhaven.navigation", data.getString("name")));
        this.data = data;
        this.focus = defaultFocus();
        this.solar = !inner(data.getString("here"));
    }

    // ------------------------------------------------------------------ panel plumbing (same server protocol as before)

    @Override
    public String kind() {
        return Panels.NAV;
    }

    @Override
    public CompoundTag ref() {
        return data.getCompound("ref");
    }

    @Override
    public void update(CompoundTag data) {
        this.data = data;
        rebuildWidgets();
    }

    private void act(String action, String arg) {
        ClientPlayNetworking.send(new ModNetwork.PanelAction(Panels.NAV, data.getCompound("ref"), action, arg));
    }

    private Component text(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, Minecraft.getInstance().level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    // ------------------------------------------------------------------ data helpers

    private String defaultFocus() {
        String here = data.getString("here");
        for (Planet p : Planets.ALL) if (!p.id().equals(here) && !options(p.id()).isEmpty()) return p.id();
        return Planets.MOON.id();
    }

    private List<CompoundTag> options(String planet) {
        List<CompoundTag> out = new ArrayList<>();
        for (Tag t : data.getList("options", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) t;
            if (o.getString("planet").equals(planet)) out.add(o);
        }
        return out;
    }

    @Nullable
    private CompoundTag chosenOption() {
        for (Tag t : data.getList("options", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) t;
            if (o.getString("dest").equals(chosen) && o.getString("planet").equals(focus)) return o;
        }
        return null;
    }

    private int fuelNow() {
        return data.getInt("fuel");
    }

    private int capacity() {
        return Math.max(1, data.getInt("capacity"));
    }

    private boolean launchable() {
        CompoundTag o = chosenOption();
        return o != null && !o.contains("problem") && data.getBoolean("landed") && data.getBoolean("seated");
    }

    /** Earth, the Moon and Mars (and their orbits) are on the close map; everything else on the solar map. */
    private static boolean inner(String planetId) {
        return Planets.byId(planetId).map(p -> p.system().equals("earth") || p.system().equals("mars")).orElse(true);
    }

    /** Open: a route is open now; NEEDS: known but something is missing; NONE: nothing to go to. */
    private enum Reach { OPEN, NEEDS, NONE }

    private Reach reach(String place) {
        List<CompoundTag> list = options(place);
        if (list.isEmpty()) return Reach.NONE;
        for (CompoundTag o : list) if (!o.contains("problem")) return Reach.OPEN;
        return Reach.NEEDS;
    }

    private boolean visited(String place) {
        for (Tag t : data.getList("visited", Tag.TAG_STRING)) if (t.getAsString().equals(place)) return true;
        return false;
    }

    private Component place(String id) {
        return Component.translatable("planet.starhaven." + id);
    }

    /** Lines describing a place before you pick it: its name, and why you can or cannot go. */
    private List<Component> placeTip(String place) {
        List<Component> lines = new ArrayList<>();
        lines.add(place(place).copy().withStyle(net.minecraft.ChatFormatting.AQUA));
        if (place.equals("jupiter_orbit")) lines.add(Component.translatable("nav.starhaven.gas_giant_jupiter").withStyle(net.minecraft.ChatFormatting.GOLD));
        if (place.equals("saturn_orbit")) lines.add(Component.translatable("nav.starhaven.gas_giant_saturn").withStyle(net.minecraft.ChatFormatting.GOLD));
        boolean orbit = Planets.byId(place).map(Planet::orbit).orElse(false);
        boolean station = data.getList("stations", Tag.TAG_COMPOUND).stream().anyMatch(t -> ((CompoundTag) t).getString("orbit").equals(place));
        if (orbit && !station && !place.equals("earth_orbit")) {
            lines.add(Component.translatable(data.getString("class").equals("wayfarer") ? "nav.starhaven.no_station_wayfarer" : "nav.starhaven.no_station_kit")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(switch (reach(place)) {
            case OPEN -> K + "reach_open";
            case NEEDS -> K + "reach_needs";
            case NONE -> K + "reach_none";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        return lines;
    }

    // ------------------------------------------------------------------ for tests, screenshots and the galaxy map

    /** The galaxy map picked a destination: show it on the Sol tab with its first route selected. The pilot still launches. */
    public void selectPlace(String planetId) {
        focus = planetId;
        chosen = "";
        solar = !inner(planetId);
        tab = Tab.SOL;
        if (minecraft != null) rebuildWidgets();
    }

    /** The place shown on the right. */
    public String focus() {
        return focus;
    }

    public Tab tab() {
        return tab;
    }

    public void showTab(Tab t) {
        tab = t;
        if (galaxy != null) galaxy.showPlan(t == Tab.PLAN);
        if (minecraft != null) rebuildWidgets();
    }

    @Nullable
    public GalaxyMapScreen galaxy() {
        return galaxy;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected UiNode build(Ui ui) {
        if (chosenOption() == null) {
            List<CompoundTag> list = options(focus);
            chosen = list.isEmpty() ? "" : list.getFirst().getString("dest");
        }
        Flex tabs = Flex.row(2);
        for (Tab t : Tab.values()) {
            tabs.add(new UiButton(() -> Component.translatable(K + "tab." + t.name().toLowerCase()), () -> showTab(t))
                .kind(UiButton.Kind.TAB).selectedWhen(() -> tab == t).id("tab_" + t.name()));
        }
        UiNode title = Parts.titleBar(Component.translatable(K + "title"),
            () -> Component.translatable(K + "subtitle", Component.translatable("ship.starhaven." + data.getString("class")), data.getString("name")),
            tabs);
        UiNode body = switch (tab) {
            case SOL -> solTab(ui);
            default -> galaxyTab();
        };
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, body.grow(1)));
    }

    // ---- Sol tab

    private UiNode solTab(Ui ui) {
        int m = margin(width, height);
        int inner = width - 2 * m - 16;
        int rightW = Mth.clamp(inner * 2 / 5, 150, 300);
        UiNode map = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            new MapNode().id("map").grow(1).min(0, 60),
            legend(),
            Text.of(() -> Component.translatable("nav.starhaven.you_are_here", place(data.getString("here")))).tone(Tone.WARN))).grow(1);

        // destinations of the focused place
        ListView<CompoundTag> dests = new ListView<>(() -> options(focus), 12, this::paintOption, o -> Component.translatable(K + "dest_says",
            text(o.getString("name")), o.getString("kind").equals("NO_STATION") ? Component.literal("—") : Component.literal(String.valueOf(o.getInt("fuel"))),
            o.contains("problem") ? text(o.getString("problem")) : Component.translatable(K + "route_open")))
            .selection(this::chosenOption, o -> {
                chosen = o.getString("dest");
                rebuildWidgets();
            }).rows(Math.max(1, Math.min(4, options(focus).size())));
        dests.id("dests");
        UiNode destPanel = new Frame(Frame.Style.DISPLAY, Flex.col(2,
            Flex.row(4, Text.of(() -> place(focus)).tone(Tone.ACCENT).grow(1),
                Text.of(Component.translatable(K + "fuel_head")).tone(Tone.DIM).end()),
            options(focus).isEmpty()
                ? Text.of(Component.translatable(focus.equals(data.getString("here")) ? "nav.starhaven.already_here" : "nav.starhaven.nothing_here")).wrap().tone(Tone.DIM)
                : dests.grow(1).min(0, 12)));

        UiNode trip = new Frame(Frame.Style.DISPLAY, journey(ui)).grow(5).min(0, 40);
        UiButton launch = new UiButton(() -> Component.translatable(K + "launch"), () -> act("launch", chosen))
            .icon("arrow").enabledWhen(this::launchable).tooltip(this::launchBlocker);
        launch.id("launch");
        UiNode right = Flex.col(4, destPanel, trip, launch).width(rightW);
        return Flex.row(6, map, right);
    }

    @Nullable
    private Component launchBlocker() {
        CompoundTag o = chosenOption();
        if (o == null) return Component.translatable("nav.starhaven.pick");
        if (o.contains("problem")) return text(o.getString("problem"));
        if (!data.getBoolean("seated")) return Component.translatable("cockpit.starhaven.sit_first");
        if (!data.getBoolean("landed")) return Component.translatable(K + "not_landed");
        return null;
    }

    private UiNode legend() {
        UiButton view = new UiButton(() -> Component.translatable(solar ? "nav.starhaven.view_inner" : "nav.starhaven.view_solar"), () -> {
            solar = !solar;
            rebuildWidgets();
        }).kind(UiButton.Kind.LIGHT);
        view.id("view");
        return new com.starhaven.client.ui.FlowRow(3,
            new Chip(() -> Component.translatable(K + "legend_open"), () -> "check", () -> Tone.GOOD),
            new Chip(() -> Component.translatable(K + "legend_needs"), () -> "warning", () -> Tone.WARN),
            new Chip(() -> Component.translatable(K + "legend_visited"), () -> "dot", () -> Tone.ACCENT),
            view);
    }

    private void paintOption(Ui ui, GuiGraphics g, CompoundTag o, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        boolean ok = !o.contains("problem");
        String kind = o.getString("kind");
        String icon = switch (kind) { case "DOCK" -> "pin"; case "NEW_STATION" -> "plus"; case "NO_STATION" -> "cross"; default -> "down"; };
        int ic = switch (kind) { case "DOCK" -> UiColors.CYAN; case "NEW_STATION" -> UiColors.TEAL; case "NO_STATION" -> 0xFF92A9B8; default -> UiColors.GO; };
        Ui.icon(g, icon, x, y + 2, ic);
        String fuel = kind.equals("NO_STATION") ? "—" : String.format("%,d", o.getInt("fuel"));
        int fw = ui.font.width("99,999") + 1;
        ui.text(g, text(o.getString("name")), x + 11, y + 1, Math.max(0, w - 11 - fw - 4), Ui.LINE,
            (ok ? Tone.NORMAL : Tone.DIM).on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        ui.text(g, Component.literal(fuel), x + w - fw - 1, y + 1, fw, Ui.LINE,
            (ok ? Tone.NORMAL : Tone.BAD).on(UiColors.Surface.DARK), true, Text.HAlign.END, mx, my);
    }

    /** The journey card: name, kind, figures, the fuel bar, the checklist and the reason it cannot go (if any). */
    private UiNode journey(Ui ui) {
        CompoundTag o = chosenOption();
        ScrollBox box = new ScrollBox(3);
        box.id("journey");
        if (o == null) {
            box.add(Text.of(Component.translatable("nav.starhaven.pick")).wrap().tone(Tone.DIM));
            List<Component> tip = placeTip(focus);
            for (int i = 1; i < tip.size(); i++) box.add(Text.of(tip.get(i).copy().withStyle(s -> s.withColor((net.minecraft.network.chat.TextColor) null))).wrap().tone(Tone.WARN));
            return box;
        }
        int cost = o.getInt("fuel");
        boolean noStation = o.getString("kind").equals("NO_STATION");
        box.add(Text.of(text(o.getString("name"))).tone(Tone.TITLE).lines(2));
        box.add(Text.of(Component.translatable("nav.starhaven.kind." + o.getString("kind").toLowerCase())).tone(Tone.DIM));
        int labelW = Parts.widest(ui, Component.translatable(K + "journey"), Component.translatable(K + "distance"),
            Component.translatable(K + "fuel"), Component.translatable(K + "air"), Component.translatable(K + "depot"));
        long km = o.getLong("km");
        box.add(stat("clock", UiColors.CYAN, K + "journey", labelW, Travel.duration(o.getInt("ticks") + 250)));
        box.add(stat("route", UiColors.TEAL, K + "distance", labelW, Component.translatable(K + "km", String.format("%,d", km))));
        if (!noStation) {
            box.add(stat("drop", UiColors.ORANGE, K + "fuel", labelW, Component.translatable(K + "fuel_value", String.format("%,d", cost),
                String.format("%,d", fuelNow()))));
        }
        Planet p = Planets.byId(o.getString("planet")).orElse(Planets.EARTH);
        box.add(Flex.row(3, Icon.of("air", p.breathable() ? UiColors.GO : UiColors.ORANGE).align(Flex.Align.START),
            Text.of(Component.translatable(p.breathable() ? "nav.starhaven.env_air" : "nav.starhaven.env_vacuum", String.format("%.2f", p.gravity())))
                .wrap().tone(p.breathable() ? Tone.GOOD : Tone.WARN).grow(1)));
        if (o.getInt("depot") > 0) box.add(stat("tank", UiColors.CYAN, K + "depot", labelW, Component.translatable(K + "depot_value", o.getInt("depot"))));
        if (!noStation) {
            int after = fuelNow() - cost;
            box.add(new Bar(() -> fuelNow() / (double) capacity(), () -> cost > fuelNow() ? UiColors.NO_GO : UiColors.ORANGE).smooth()
                .marker(() -> Math.max(0, after) / (double) capacity(), () -> 0xFFFFFFFF)
                .says(() -> Component.translatable("nav.starhaven.fuel_line", fuelNow(), cost, after)));
            box.add(Text.of(Component.translatable(after >= 0 ? K + "after" : K + "short_by", String.format("%,d", Math.abs(after))))
                .tone(after >= 0 ? Tone.DIM : Tone.BAD));
        }
        // the checklist: what this launch needs (never colour alone: a tick or a cross, and the words)
        box.add(Parts.check(() -> !o.contains("problem"), () -> o.contains("problem") ? text(o.getString("problem")) : Component.translatable(K + "route_open")));
        if (!noStation) box.add(Parts.check(() -> cost <= fuelNow(), () -> Component.translatable(K + "check_fuel")));
        box.add(Parts.check(() -> data.getBoolean("seated"), () -> Component.translatable(data.getBoolean("seated") ? K + "check_seated" : "cockpit.starhaven.sit_first")));
        box.add(Parts.check(() -> data.getBoolean("landed"), () -> Component.translatable(data.getBoolean("landed") ? K + "check_landed" : K + "not_landed")));
        if (o.contains("note")) box.add(Text.of(text(o.getString("note"))).wrap().tone(Tone.WARN));
        box.add(Text.of(Component.translatable("nav.starhaven.ship_line", Component.translatable("ship.starhaven." + data.getString("class")),
            fuelNow(), capacity(), data.getInt("condition"))).wrap().tone(Tone.DIM));
        return box;
    }

    private UiNode stat(String icon, int colour, String labelKey, int labelW, Component value) {
        return Flex.row(3, Icon.of(icon, colour).align(Flex.Align.CENTER), Text.of(Component.translatable(labelKey)).tone(Tone.DIM).width(labelW),
            Text.of(value).end().grow(1));
    }

    // ---- Galaxy and Plan tabs

    private UiNode galaxyTab() {
        if (galaxy == null) {
            galaxy = new GalaxyMapScreen(this, ref(), false).embedded(p -> selectPlace(p.id()));
            galaxy.showPlan(tab == Tab.PLAN);
        }
        galaxy.init(minecraft, width, height);
        UiNode here = new UiButton(() -> Component.translatable("galaxy.starhaven.here"), () -> galaxy.centreHere()).kind(UiButton.Kind.LIGHT).icon("here");
        UiNode fit = new UiButton(() -> Component.translatable("galaxy.starhaven.fit"), () -> galaxy.fitView()).kind(UiButton.Kind.LIGHT);
        return Flex.col(4,
            new GalaxyNode().id("galaxy").grow(1),
            Flex.row(4, Text.of(Component.translatable(tab == Tab.PLAN ? K + "plan_help" : K + "galaxy_help")).tone(Tone.DIM).grow(1)
                .align(Flex.Align.CENTER), here.id("here"), fit.id("fit")));
    }

    /** The embedded galaxy map: drawn by {@link GalaxyMapScreen}, mouse and keys passed through to it. */
    private final class GalaxyNode extends UiNode {
        private boolean dragging;

        @Override
        public boolean interactive() {
            return true;
        }

        @Override
        protected void arrange(Ui ui) {
            if (galaxy != null) galaxy.embed(x, y, w, h);
        }

        @Override
        protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (galaxy != null) galaxy.renderEmbedded(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (galaxy == null || !contains(mx, my)) return false;
            dragging = true;
            return galaxy.mouseClicked(mx, my, button);
        }

        @Override
        public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
            return galaxy != null && galaxy.mouseDragged(mx, my, button, dx, dy);
        }

        @Override
        public boolean mouseReleased(double mx, double my, int button) {
            dragging = false;
            return galaxy != null && galaxy.mouseReleased(mx, my, button);
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double dx, double dy) {
            return galaxy != null && contains(mx, my) && galaxy.mouseScrolled(mx, my, dx, dy);
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (galaxy == null || !focused) return false;
            if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_ESCAPE) return false;
            return galaxy.keyPressed(key, scan, modifiers);
        }

        @Override
        public Component narration() {
            return Component.translatable(tab == Tab.PLAN ? K + "plan_says" : K + "galaxy_says");
        }
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        UiNode g = ui == null ? null : ui.find("galaxy");
        if (g instanceof GalaxyNode node && node.dragging) return node.mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (tab != Tab.SOL && galaxy != null && !ui.hasTooltip()) galaxy.renderEmbeddedTooltip(g, mouseX, mouseY);
    }

    @Override
    public void tick() {
        super.tick();
        if (galaxy != null && tab != Tab.SOL) galaxy.tick();
    }

    // ------------------------------------------------------------------ the Sol map

    /** A clickable place on the solar map: centre (design space), radius, colour, and the place it selects. */
    private record Spot(String place, int x, int y, int r, int colour) {}

    private static final List<Spot> SPOTS = List.of(
        new Spot("mercury", 26, 84, 3, 0xFF9C8F86),
        new Spot("venus", 44, 104, 5, 0xFFE3B96A),
        new Spot("earth", 66, 78, 5, 0xFF3D7FD1),
        new Spot("moon", 74, 70, 2, 0xFFB8BDC4),
        new Spot("mars", 88, 108, 4, 0xFFC1663B),
        new Spot("asteroid_belt", 108, 88, 6, 0xFF8D8378),
        new Spot("jupiter_orbit", 133, 72, 11, 0xFFD8A877),
        new Spot("europa", 149, 88, 2, 0xFFD9CFC0),
        new Spot("saturn_orbit", 160, 118, 9, 0xFFE5CD94),
        new Spot("titan", 147, 136, 3, 0xFFD49A4A),
        new Spot("enceladus", 172, 101, 2, 0xFFF2F6F8));

    private static final int SUN_Y = 92;

    private static int[] innerCentre(String body) {
        return switch (body) {
            case "earth" -> new int[]{58, 104};
            case "mars" -> new int[]{148, 118};
            default -> new int[]{128, 44};
        };
    }

    private static int bodyRadius(String body) {
        return body.equals("earth") ? 26 : body.equals("mars") ? 16 : 13;
    }

    private static int orbitRadius(String body) {
        return body.equals("earth") ? 40 : body.equals("mars") ? 24 : 25;
    }

    private static String surfaceId(String body) {
        return switch (body) { case "earth" -> Planets.EARTH.id(); case "mars" -> Planets.MARS.id(); default -> Planets.MOON.id(); };
    }

    private static String orbitId(String body) {
        return switch (body) { case "earth" -> Planets.EARTH_ORBIT.id(); case "mars" -> Planets.MARS_ORBIT.id(); default -> Planets.LUNAR_ORBIT.id(); };
    }

    /** The places the map offers, in keyboard order. */
    private List<String> mapPlaces() {
        List<String> out = new ArrayList<>();
        if (solar) {
            for (Spot s : SPOTS) out.add(s.place());
        } else {
            for (String b : BODIES) {
                out.add(surfaceId(b));
                out.add(orbitId(b));
            }
        }
        return out;
    }

    private void pick(String place) {
        focus = place;
        chosen = "";
        if (solar && inner(place)) solar = false;   // Earth, Moon and Mars open the close map
        rebuildWidgets();
    }

    /** The map: drawn from a fixed design scaled to its box; click (or arrow keys + Enter) to choose a place. */
    private final class MapNode extends UiNode {
        private float k;
        private int ox, oy;
        @Nullable private String hoveredPlace;
        /** Label boxes placed this frame (labels never overlap: one that would is left out; hover shows the name). */
        private final List<int[]> placed = new ArrayList<>();

        @Override
        public boolean interactive() {
            return true;
        }

        @Override
        protected int prefW(Ui ui) {
            return DESIGN_W;
        }

        @Override
        protected int prefH(Ui ui, int width) {
            return 100;
        }

        @Override
        protected void arrange(Ui ui) {
            k = Math.max(0.5f, Math.min(w / (float) DESIGN_W, h / (float) DESIGN_H));
            ox = x + (int) ((w - DESIGN_W * k) / 2);
            oy = y + (int) ((h - DESIGN_H * k) / 2);
        }

        private int px(double dx) {
            return ox + Math.round((float) dx * k);
        }

        private int py(double dy) {
            return oy + Math.round((float) dy * k);
        }

        private int r(double dr) {
            return Math.max(1, Math.round((float) dr * k));
        }

        @Nullable
        private String placeAt(double mx, double my) {
            if (!contains(mx, my)) return null;
            if (solar) {
                for (Spot s : SPOTS) if (Math.hypot(mx - px(s.x()), my - py(s.y())) <= r(s.r()) + 3) return s.place();
                return null;
            }
            for (String body : BODIES) {
                int[] c = innerCentre(body);
                double d = Math.hypot(mx - px(c[0]), my - py(c[1]));
                if (d <= r(bodyRadius(body)) + 3) return surfaceId(body);
                if (Math.abs(d - r(orbitRadius(body))) <= 5) return orbitId(body);
            }
            return null;
        }

        @Override
        protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            placed.clear();
            hoveredPlace = placeAt(mouseX, mouseY);
            long time = minecraft.level.getGameTime();
            g.enableScissor(x, y, x + w, y + h);
            for (int i = 0; i < 60; i++) {   // stars
                int sx = x + 2 + Math.floorMod(i * 73 + 11, Math.max(1, w - 4)), sy = y + 2 + Math.floorMod(i * 41 + 7, Math.max(1, h - 4));
                g.fill(sx, sy, sx + 1, sy + 1, (i % 3 == 0) ? 0xFFB8C8D8 : 0xFF5A6E80);
            }
            if (solar) drawSolar(ui, g, mouseX, mouseY, time);
            else drawInner(ui, g, mouseX, mouseY, time);
            g.disableScissor();
            TextAudit_box();
            // the place under the mouse (or chosen with the keyboard): its name and what it is for
            if (hoveredPlace != null) ui.tooltip(placeTip(hoveredPlace), mouseX, mouseY);
            else if (focused && ui.keyboardFocus()) ui.tooltip(placeTip(focus), x + w / 2, y + h);
        }

        private void TextAudit_box() {
            com.starhaven.client.ui.TextAudit.box(x, y, w, h);
        }

        /** A label centred at (cx, top), moved inside the map; left out if it would overlap another label. */
        private void label(Ui ui, GuiGraphics g, Component text, int cx, int top, int colour, int mouseX, int mouseY) {
            int lw = ui.font.width(text) + 1;
            if (lw > w - 4) return;
            int lx = Mth.clamp(cx - lw / 2, x + 2, x + w - 2 - lw);
            int ly = Mth.clamp(top, y + 2, y + h - 2 - Ui.LINE);
            int[] r = {lx - 1, ly, lx + lw + 1, ly + Ui.LINE};
            for (int[] p : placed) if (r[0] < p[2] && p[0] < r[2] && r[1] < p[3] && p[1] < r[3]) return;
            placed.add(r);
            ui.text(g, text, lx, ly, lw, Ui.LINE, colour, true, Text.HAlign.START, mouseX, mouseY);
        }

        private void markers(GuiGraphics g, String place, int cx, int cy, int rr) {
            Reach re = reach(place);
            if (re != Reach.NONE) Ui.icon(g, re == Reach.OPEN ? "check" : "warning", cx + rr - 1, cy - rr - 7, re == Reach.OPEN ? UiColors.GO : UiColors.ORANGE);
            if (visited(place)) Ui.icon(g, "dot", cx - rr - 7, cy - rr - 7, UiColors.CYAN);
        }

        private void hereMarker(Ui ui, GuiGraphics g, int cx, int cy, long time, int mouseX, int mouseY) {
            int pulse = (int) (time % 20) / 5;
            g.fill(cx - 2 - pulse, cy - 2 - pulse, cx + 3 + pulse, cy + 3 + pulse, 0x55F2922E);
            g.fill(cx - 2, cy - 2, cx + 3, cy + 3, UiColors.ORANGE);
        }

        private void drawSolar(Ui ui, GuiGraphics g, int mouseX, int mouseY, long time) {
            int sunX = px(0), sunY = py(SUN_Y);
            for (int rr = 30; rr > 0; rr -= 3) {
                int a = (int) (0x50 * (1 - rr / 30.0)) + 0x10;
                Dial.disc(g, sunX, sunY, r(rr + 8), (a << 24) | 0xFFC060);
            }
            Dial.disc(g, sunX, sunY, r(12), 0xFFFFE6A0);
            for (Spot s : SPOTS) {   // orbit arcs, faint
                if (s.place().equals("moon") || s.place().equals("europa") || s.place().equals("titan") || s.place().equals("enceladus")) continue;
                for (int a = -50; a <= 50; a += 2) {
                    double rad = Math.toRadians(a);
                    int ax = px(Math.cos(rad) * s.x()), ay = py(SUN_Y + Math.sin(rad) * s.x() * 1.1);
                    g.fill(ax, ay, ax + 1, ay + 1, 0xFF22384A);
                }
            }
            for (int i = 0; i < 80; i++) {   // the belt
                double a = Math.toRadians(-48 + i * 1.2);
                int rr = 104 + Math.floorMod(i * 7, 9);
                int bx = px(Math.cos(a) * rr), by = py(SUN_Y + Math.sin(a) * rr * 1.1);
                g.fill(bx, by, bx + 1, by + 1, 0xFF6E6458);
            }
            String here = data.getString("here");
            for (Spot s : SPOTS) {
                int cx = px(s.x()), cy = py(s.y()), rr = r(s.r());
                boolean f = focus.equals(s.place());
                if (s.place().equals("saturn_orbit")) {
                    for (int a = 0; a < 360; a += 4) {
                        double rad = Math.toRadians(a);
                        int rx = cx + (int) Math.round(Math.cos(rad) * (rr + r(6))), ry = cy + (int) Math.round(Math.sin(rad) * r(3));
                        g.fill(rx, ry, rx + 1, ry + 1, 0xFFB8A070);
                    }
                }
                if (!s.place().equals("asteroid_belt")) {
                    if (f) Dial.disc(g, cx, cy, rr + 2, UiColors.TEAL);
                    Dial.disc(g, cx, cy, rr, s.colour());
                } else if (f) {
                    ring(g, cx, cy, rr + 2, UiColors.TEAL);
                }
                if (s.place().equals("jupiter_orbit")) {
                    g.fill(cx - rr + 2, cy - rr / 3, cx + rr - 1, cy - rr / 3 + 1, 0xFFB07850);
                    g.fill(cx - rr + 1, cy + rr / 4, cx + rr, cy + rr / 4 + 1, 0xFFB88A60);
                }
                if (s.place().equals(hoveredPlace) && !f) ring(g, cx, cy, rr + 3, 0xFF8FB8D0);
                markers(g, s.place(), cx, cy, rr);
            }
            for (Spot s : SPOTS) {
                boolean at = s.place().equals(here) || Planets.byId(here).map(p -> !p.orbit() && Planets.orbitOf(p).id().equals(s.place())
                    && SPOTS.stream().noneMatch(x -> x.place().equals(here))).orElse(false);
                if (at) hereMarker(ui, g, px(s.x()) - r(s.r()) - 3, py(s.y()) + r(s.r()) + 1, time, mouseX, mouseY);
            }
            // labels: the focused place first, then the others where they fit
            for (Spot s : SPOTS) if (s.place().equals(focus)) label(ui, g, place(s.place()), px(s.x()), py(s.y()) + r(s.r()) + 3, UiColors.CYAN, mouseX, mouseY);
            for (Spot s : SPOTS) {
                if (s.place().equals(focus) || s.r() < 3) continue;
                label(ui, g, place(s.place()), px(s.x()), py(s.y()) + r(s.r()) + 3, 0xFF92A9B8, mouseX, mouseY);
            }
        }

        private void drawInner(Ui ui, GuiGraphics g, int mouseX, int mouseY, long time) {
            int[] e = innerCentre("earth"), mo = innerCentre("moon"), ma = innerCentre("mars");
            dashed(g, px(e[0]), py(e[1]), px(mo[0]), py(mo[1]), 0xFF2B4A60);
            dashed(g, px(e[0] + 40), py(e[1] + 4), px(ma[0] - 24), py(ma[1]), 0xFF5A3A2A);
            List<Object[]> labels = new ArrayList<>();
            for (String body : BODIES) {
                int[] c = innerCentre(body);
                int cx = px(c[0]), cy = py(c[1]), br = r(bodyRadius(body)), or = r(orbitRadius(body));
                String orbit = orbitId(body), surface = surfaceId(body);
                boolean orbitFocus = focus.equals(orbit), surfaceFocus = focus.equals(surface);
                boolean orbitHover = orbit.equals(hoveredPlace), surfaceHover = surface.equals(hoveredPlace);
                ring(g, cx, cy, or, orbitFocus ? UiColors.TEAL : orbitHover ? 0xFF8FB8D0 : 0xFF35556B);
                Dial.disc(g, cx, cy, br + (surfaceFocus || surfaceHover ? 2 : 0), surfaceFocus ? UiColors.TEAL : surfaceHover ? 0xFF8FB8D0 : 0xFF0A141E);
                Dial.disc(g, cx, cy, br, body.equals("earth") ? 0xFF3D7FD1 : body.equals("mars") ? 0xFFC1663B : 0xFFB8BDC4);
                ResourceLocation tex = body.equals("earth") ? ICON_EARTH : body.equals("mars") ? ICON_MARS : ICON_MOON;
                if (minecraft.getResourceManager().getResource(tex).isPresent()) g.blit(tex, cx - br, cy - br, 0, 0, br * 2, br * 2, br * 2, br * 2);
                int n = 0;
                for (Tag t : data.getList("stations", Tag.TAG_COMPOUND)) {
                    if (!((CompoundTag) t).getString("orbit").equals(orbit)) continue;
                    double a = -0.6 + n * 0.9;
                    int sx = cx + (int) (Math.cos(a) * or), sy = cy + (int) (Math.sin(a) * or);
                    g.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFF0A141E);
                    g.fill(sx - 2, sy - 2, sx + 3, sy + 3, UiColors.CYAN);
                    if (minecraft.getResourceManager().getResource(ICON_STATION).isPresent()) g.blit(ICON_STATION, sx - 5, sy - 5, 0, 0, 10, 10, 10, 10);
                    n++;
                }
                markers(g, surface, cx, cy, br);
                markers(g, orbit, cx + (int) (or * Math.cos(Math.toRadians(-125))), cy + (int) (or * Math.sin(Math.toRadians(-125))), 2);
                labels.add(new Object[]{surface, cx, cy + br + 3, surfaceFocus});
                labels.add(new Object[]{orbit, cx, cy - or - Ui.LINE - 1, orbitFocus});
            }
            String here = data.getString("here");
            if (inner(here)) Planets.byId(here).ifPresent(p -> {
                int[] c = innerCentre(p.body());
                int rr = p.orbit() ? r(orbitRadius(p.body())) : r(bodyRadius(p.body()));
                hereMarker(ui, g, px(c[0]) - (int) (rr * 0.7), py(c[1]) - (int) (rr * 0.7), time, mouseX, mouseY);
            });
            labels.sort((a, b) -> Boolean.compare((boolean) b[3], (boolean) a[3]));   // the focused place's label first
            for (Object[] l : labels) {
                boolean f = (boolean) l[3];
                label(ui, g, place((String) l[0]), (int) l[1], (int) l[2], f ? UiColors.CYAN : 0xFF92A9B8, mouseX, mouseY);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0) return false;
            String p = placeAt(mx, my);
            if (p == null) return false;
            if (owner != null) owner.click();
            pick(p);
            return true;
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (!focused) return false;
            List<String> places = mapPlaces();
            int i = places.indexOf(focus);
            if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_DOWN) {
                if (owner != null) owner.click();
                pick(places.get(Math.floorMod(i + 1, places.size())));
                return true;
            }
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_UP) {
                if (owner != null) owner.click();
                pick(places.get(Math.floorMod(i - 1, places.size())));
                return true;
            }
            return false;
        }

        @Override
        public Component narration() {
            return Component.translatable(K + "map_says", place(focus), placeTip(focus).getLast());
        }
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        int n = Math.max(24, r * 6);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void dashed(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        for (int i = 0; i < steps; i += 4) {
            int x = x1 + (x2 - x1) * i / steps, y = y1 + (y2 - y1) * i / steps;
            g.fill(x, y, x + 2, y + 1, color);
        }
    }
}

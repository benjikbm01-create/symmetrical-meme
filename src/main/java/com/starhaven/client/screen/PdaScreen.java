package com.starhaven.client.screen;

import com.starhaven.client.ClientState;
import com.starhaven.client.settings.SettingsScreen;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextView;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.PlayerData;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Personal Data Assistant (Stage 7): hints, the handbook (searchable, in sections), scans and research, recipes,
 * planets, the map of known places and your status, as tabs of one full-screen console. Each tab is a list on the left
 * and the chosen entry on the right (its text scrolls by whole lines); the map tab draws the chart of places around
 * you; the status tab shows your air (time left at the rate you breathe now), radiation and suit modules as gauges. The
 * title strip opens the crew panel, the galaxy map and the Starhaven settings.
 */
public class PdaScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.pda.";

    private enum Tab {
        GUIDE("info"), HANDBOOK("book"), DATABASE("search"), BLUEPRINTS("gear"), PLANETS("star"), MAP("map"), STATUS("person");

        final String icon;

        Tab(String icon) {
            this.icon = icon;
        }
    }

    /** Handbook sections: a chapter belongs to the first whose test matches its id. */
    private enum Section {
        ALL, BASICS, HABITATS, POWER, TRAVEL, ODYSSEY, PLACES, SCIENCE;

        static Section of(String id) {
            if (id.startsWith("odyssey")) return ODYSSEY;
            if (id.startsWith("place_") || id.endsWith("_system") || id.startsWith("road_to") || id.startsWith("halcyon")
                || id.startsWith("obsidian_") || id.startsWith("nyx_") || id.startsWith("elysian_") || id.equals("deep_space")) return PLACES;
            if (id.startsWith("habitat") || id.equals("first_habitat")) return HABITATS;
            if (id.contains("power") || id.equals("industry") || id.equals("fuel") || id.startsWith("resources")) return POWER;
            if (id.startsWith("research") || id.contains("science") || id.contains("observatory") || id.equals("galaxy") || id.equals("exploration")) return SCIENCE;
            if (id.contains("flight") || id.equals("spacecraft") || id.equals("ship_upgrades") || id.equals("journeys") || id.equals("landing_pads")
                || id.equals("stations") || id.equals("condor") || id.equals("vehicles") || id.equals("submersible") || id.equals("propulsion")
                || id.equals("transport_hubs") || id.equals("crews")) return TRAVEL;
            return BASICS;
        }
    }

    private record Entry(Component title, Component text, ItemStack icon, boolean enabled, String key) {}

    private static Tab lastTab = Tab.GUIDE;
    private static Section lastSection = Section.ALL;
    private static String lastQuery = "";
    private Tab tab = lastTab;
    @Nullable private String selectedKey;

    /** Handbook chapter ids (assets/starhaven/handbook.json), read once. */
    private static List<String> chapters;

    private static List<String> chapters() {
        if (chapters != null) return chapters;
        List<String> out = new ArrayList<>();
        try {
            var res = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(com.starhaven.Starhaven.id("handbook.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    var json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for (var e : json.getAsJsonArray("chapters")) out.add(e.getAsString());
                }
            }
        } catch (Exception e) {
            com.starhaven.Starhaven.LOG.error("Could not read the handbook chapter list", e);
        }
        chapters = out;
        return out;
    }

    public PdaScreen() {
        super(Component.translatable("item.starhaven.pda"));
    }

    /** Opens on the Map tab. */
    public static PdaScreen map() {
        lastTab = Tab.MAP;
        return new PdaScreen();
    }

    /** Opens on a tab by name ("guide", "handbook", "database", "blueprints", "planets", "map", "status"). */
    public static PdaScreen tab(String name) {
        lastTab = Tab.valueOf(name.toUpperCase(Locale.ROOT));
        if (lastTab == Tab.HANDBOOK) {
            lastQuery = "";
            lastSection = Section.ALL;
        }
        return new PdaScreen();
    }

    /** Opens the handbook with this search (tests and screenshots). */
    public static PdaScreen handbook(String query) {
        lastTab = Tab.HANDBOOK;
        lastSection = Section.ALL;
        lastQuery = query;
        return new PdaScreen();
    }

    private void show(Tab t) {
        tab = t;
        lastTab = t;
        selectedKey = null;
        rebuildWidgets();
    }

    // ------------------------------------------------------------------ entries (same content as before)

    private List<Entry> entries() {
        PlayerData data = minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER);
        List<Entry> out = new ArrayList<>();
        switch (tab) {
            case HANDBOOK -> {
                String q = lastQuery.trim().toLowerCase(Locale.ROOT);
                for (String id : chapters()) {
                    if (!HandbookGates.visible(id)) continue;   // Stage 7D: equipment chapters wait for the material
                    if (lastSection != Section.ALL && Section.of(id) != lastSection) continue;
                    Component title = Component.translatable("handbook.starhaven." + id + ".title");
                    Component text = Component.translatable("handbook.starhaven." + id + ".text");
                    if (!q.isEmpty() && !title.getString().toLowerCase(Locale.ROOT).contains(q) && !text.getString().toLowerCase(Locale.ROOT).contains(q)) continue;
                    out.add(new Entry(title, text, new ItemStack(ModItems.PDA), true, id));
                }
            }
            case GUIDE -> {
                out.add(new Entry(Component.translatable("pda.starhaven.basics"), Component.translatable("pda.starhaven.basics.text"),
                    new ItemStack(ModItems.PDA), true, "basics"));
                for (String id : Hints.ALL) {
                    if (!data.hasSeenHint(id)) continue;
                    out.add(new Entry(Component.translatable("hint.starhaven." + id + ".title"),
                        Component.translatable("hint.starhaven." + id + ".text"), new ItemStack(Items.PAPER), true, id));
                }
            }
            case DATABASE -> {
                for (Discovery d : Discoveries.ALL) {
                    boolean known = data.hasDiscovered(d.id());
                    if (d.isCreature() && !known) continue;     // lifeforms are only listed once scanned
                    // Stage 6H: nothing of an undiscovered deep-space place is listed
                    if (!known && Planets.byId(d.where()).map(pl -> !com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, pl)).orElse(false)) continue;
                    out.add(known ? new Entry(d.title(), d.text(), new ItemStack(d.icon()), true, d.id())
                        : new Entry(Component.translatable("pda.starhaven.unknown", Component.translatable("planet.starhaven." + d.where())),
                        Component.translatable("pda.starhaven.unknown.text"), new ItemStack(Items.BARRIER), false, d.id()));
                }
                for (com.starhaven.science.Research r : com.starhaven.science.Research.values()) {
                    boolean done = data.hasDiscovered(r.id());
                    Component text = Component.empty().append(Component.translatable("research.starhaven." + r.id() + ".desc")).append("\n\n")
                        .append(done ? r.unlocks() : Component.translatable("pda.starhaven.research_needs", r.samples, r.sample().getDescription()));
                    out.add(new Entry(Component.translatable("pda.starhaven.research_entry", r.title()), text, new ItemStack(r.sample()), done, "research_" + r.id()));
                }
                for (String obs : new String[]{com.starhaven.science.Observatory.EARTH, com.starhaven.science.Observatory.MOON}) {
                    if (!data.hasDiscovered(obs)) continue;
                    out.add(new Entry(Component.translatable("observation.starhaven." + obs + ".title"),
                        Component.translatable("observation.starhaven." + obs + ".text"), new ItemStack(ModItems.TELESCOPE), true, obs));
                }
            }
            case BLUEPRINTS -> {
                for (FabricatorRecipe r : FabricatorRecipes.all()) {
                    if (!r.unlocked(data.discoveries())) continue;
                    out.add(new Entry(r.result().getDescription(), Component.empty().append(r.category().title()).append(": ").append(r.description()),
                        new ItemStack(r.result()), true, r.id()));
                }
            }
            case PLANETS -> {
                for (Planet p : Planets.ALL) {
                    if (!com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, p)) continue;   // Stage 6H
                    Component stats = Component.translatable("pda.starhaven.planet_stats",
                        Component.translatable(p.breathable() ? "pda.starhaven.breathable" : "pda.starhaven.vacuum"),
                        String.format("%.2f", p.gravity()), p.sunlight());
                    out.add(new Entry(p.displayName(), Component.empty().append(p.description()).append("\n\n").append(stats),
                        new ItemStack(p == Planets.MOON ? ModItems.LUNAR_REGOLITH : p.orbit() ? ModItems.STATION_KIT : Items.GRASS_BLOCK), true, p.id()));
                }
            }
            case MAP -> {
                var player = minecraft.player;
                List<CompoundTag> points = new ArrayList<>();
                for (net.minecraft.nbt.Tag t : com.starhaven.client.stage3.Stage3Client.waypoints.getList("points", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                    points.add((CompoundTag) t);
                }
                points.sort(java.util.Comparator.comparingDouble(p -> Math.pow(p.getInt("x") - player.getX(), 2) + Math.pow(p.getInt("z") - player.getZ(), 2)));
                out.add(new Entry(Component.translatable("pda.starhaven.map_here"), Component.translatable("pda.starhaven.map_here.text",
                    player.getBlockX(), player.getBlockY(), player.getBlockZ()), new ItemStack(Items.COMPASS), true, "here"));
                int i = 0;
                for (var p : points) {
                    int k = p.getInt("k");
                    String name = p.getString("n").isEmpty() ? Component.translatable("waypoint.starhaven." + k).getString() : p.getString("n");
                    int dx = p.getInt("x") - player.getBlockX(), dz = p.getInt("z") - player.getBlockZ();
                    String dir = (dz < -Math.abs(dx) / 2 ? "N" : dz > Math.abs(dx) / 2 ? "S" : "") + (dx > Math.abs(dz) / 2 ? "E" : dx < -Math.abs(dz) / 2 ? "W" : "");
                    out.add(new Entry(Component.literal(name), Component.translatable("pda.starhaven.map_point",
                        Component.translatable("waypoint.starhaven." + k), (int) Math.sqrt(dx * dx + dz * dz), dir.isEmpty() ? "·" : dir,
                        p.getInt("x"), p.getInt("y"), p.getInt("z")), new ItemStack(switch (k) {
                            case 0 -> ModItems.SURVEY_BEACON;
                            case 1 -> ModItems.PATHFINDER_ROVER_KIT;
                            case 2 -> ModItems.SKYLARK_KIT;
                            case 3 -> ModItems.HABITAT_BUILDER;
                            case 4 -> ModItems.DOCKING_PORT;
                            default -> ModItems.SURVEY_RECORDS;
                        }), true, "point_" + (i++) + "_" + p.getInt("x") + "_" + p.getInt("z")));
                }
            }
            case STATUS -> {
                int total = Oxygen.total(minecraft.player), cap = Oxygen.totalCapacity(minecraft.player);
                Component text = Component.translatable("pda.starhaven.status.text",
                    Planets.of(minecraft.level.dimension()).map(Planet::displayName).orElse(Component.literal("?")),
                    Component.translatable("hud.starhaven.air." + ClientState.air.name().toLowerCase(Locale.ROOT)),
                    Component.translatable(Oxygen.wearsFullSuit(minecraft.player) ? "pda.starhaven.suit_on" : "pda.starhaven.suit_off"),
                    Oxygen.time(ClientState.secondsLeft(total)), Oxygen.time(ClientState.secondsLeft(cap)),
                    Discoveries.ALL.stream().filter(d -> data.hasDiscovered(d.id())).count(), Discoveries.ALL.size());
                out.add(new Entry(Component.translatable("pda.starhaven.status"), text, new ItemStack(ModItems.SPACESUIT_HELMET), true, "status"));
                var chest = minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                Component modules = Component.empty();
                for (String m : com.starhaven.survival.Suits.modules(chest)) {
                    modules = modules.copy().append("• ").append(Component.translatable("item.starhaven." + m)).append("\n");
                }
                out.add(new Entry(Component.translatable("pda.starhaven.suit"), Component.translatable("pda.starhaven.suit.text",
                    com.starhaven.survival.Suits.modules(chest).size(), com.starhaven.survival.Suits.SLOTS, modules,
                    ClientState.radiation * 100 / 300), new ItemStack(ModItems.SPACESUIT_CHESTPLATE), true, "suit"));
                net.minecraft.core.BlockPos wp = minecraft.player.getAttached(ModAttachments.WAYPOINT);
                if (wp != null) {
                    out.add(new Entry(Component.translatable("pda.starhaven.waypoint"), Component.translatable("pda.starhaven.waypoint.text",
                        wp.getX(), wp.getZ()), new ItemStack(ModItems.TELESCOPE), true, "waypoint"));
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ layout

    @Nullable
    private Entry selected(List<Entry> list) {
        for (Entry e : list) if (e.key().equals(selectedKey)) return e;
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean narrow = width - 2 * margin(width, height) < 520;
        UiButton crew = new UiButton(() -> Component.translatable("pda.starhaven.crew_button"),
            () -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.PanelAction(
                com.starhaven.space.Panels.CREW, new CompoundTag(), "open", ""))).kind(UiButton.Kind.LIGHT).icon("person").id("crew");
        UiButton galaxy = new UiButton(() -> Component.translatable("pda.starhaven.galaxy_button"),
            () -> com.starhaven.client.galaxy.GalaxyClient.open(this)).kind(UiButton.Kind.LIGHT).icon("star").id("galaxy");
        UiButton settings = new UiButton(() -> Component.translatable(K + "settings"), () -> minecraft.setScreen(new SettingsScreen(this)))
            .kind(UiButton.Kind.LIGHT).icon("gear").id("settings");
        // Stage 7F: the Discovery Log (lifeforms, plants, geology, worlds, science); Esc comes back here
        UiButton log = new UiButton(() -> Component.translatable("pda.starhaven.log_button"),
            () -> minecraft.setScreen(new com.starhaven.client.wildlife.DiscoveryLogScreen(this))).kind(UiButton.Kind.LIGHT).icon("eye").id("log");
        if (narrow) {
            log.iconOnly();
            crew.iconOnly();
            galaxy.iconOnly();
            settings.iconOnly();
        }
        UiNode title = Parts.titleBar(this.title, null, log, crew, galaxy, settings);

        FlowRow tabs = new FlowRow(2);
        for (Tab t : Tab.values()) {
            UiButton b = new UiButton(() -> Component.translatable("pda.starhaven.tab." + t.name().toLowerCase(Locale.ROOT)), () -> show(t))
                .kind(UiButton.Kind.TAB).icon(t.icon).selectedWhen(() -> tab == t).id("tab_" + t.name().toLowerCase(Locale.ROOT));
            tabs.add(b);
        }

        List<Entry> entries = entries();
        Entry sel = selected(entries);
        if (sel != null) selectedKey = sel.key();
        ListView<Entry> list = new ListView<>(() -> entries, 18, this::paintEntry, Entry::title)
            .selection(() -> selected(entries), e -> {
                selectedKey = e.key();
                rebuildWidgets();
            });
        list.id("list_" + tab.name());
        Flex left = Flex.col(3);
        if (tab == Tab.HANDBOOK) {
            UiTextField search = new UiTextField(ui, Component.translatable(K + "search"), lastQuery, 40)
                .hint(Component.translatable(K + "search_hint")).onChange(v -> {
                    lastQuery = v;
                    selectedKey = null;
                    rebuildWidgets();
                });
            search.id("search");
            left.add(Flex.row(3, Icon.of("search", UiColors.TEAL).align(Flex.Align.CENTER), search.grow(1)));
            FlowRow sections = new FlowRow(2);
            for (Section s : Section.values()) {
                sections.add(new UiButton(() -> Component.translatable(K + "section." + s.name().toLowerCase(Locale.ROOT)), () -> {
                    lastSection = s;
                    selectedKey = null;
                    rebuildWidgets();
                }).kind(UiButton.Kind.TAB).selectedWhen(() -> lastSection == s).id("section_" + s.name().toLowerCase(Locale.ROOT)));
            }
            left.add(sections);
            left.add(Text.of(Component.translatable(K + "found", entries.size(), chapters().size())).tone(Tone.DIM));
        }
        left.add(new Frame(Frame.Style.DISPLAY, entries.isEmpty()
            ? Text.of(Component.translatable(tab == Tab.HANDBOOK ? K + "no_match" : K + "empty")).wrap().tone(Tone.DIM) : list.grow(1)).grow(1));

        UiNode right = detail(sel);
        UiNode main = Flex.row(5, left.grow(2).min(120, 0), right.grow(3));
        return new Frame(Frame.Style.PANEL, Flex.col(4, title, tabs, main.grow(1)));
    }

    private UiNode detail(@Nullable Entry e) {
        if (e == null) return new Frame(Frame.Style.DISPLAY, Text.of(Component.translatable(K + "empty")).tone(Tone.DIM).wrap());
        Flex col = Flex.col(3,
            Flex.row(5, new ItemIcon(e::icon).align(Flex.Align.CENTER), Text.of(e.title()).tone(Tone.ACCENT).lines(2).grow(1).align(Flex.Align.CENTER)));
        if (tab == Tab.STATUS && e.key().equals("status")) col.add(statusGauges());
        TextView text = TextView.of(e::text, e.enabled() ? Tone.NORMAL : Tone.DIM).rows(tab == Tab.MAP ? 4 : 30);
        text.id("text_" + tab.name() + "_" + e.key());
        col.add(tab == Tab.MAP ? text : text.grow(1));
        if (tab == Tab.MAP) col.add(new Paint(120, 120, this::drawMap).says(() -> Component.translatable(K + "map_says")).grow(1).min(0, 40));
        return new Frame(Frame.Style.DISPLAY, col);
    }

    /** Your air (time left at the rate you breathe now), radiation dose. */
    private UiNode statusGauges() {
        int labelW = Parts.widest(ui, Component.translatable(K + "air"), Component.translatable(K + "radiation"));
        return Flex.col(3,
            Parts.gaugeRow("o2", 0xFF5BC8F5, Component.translatable(K + "air"), labelW,
                new Bar(() -> Oxygen.totalCapacity(minecraft.player) == 0 ? 0 : Oxygen.total(minecraft.player) / (double) Oxygen.totalCapacity(minecraft.player),
                    () -> 0xFF5BC8F5).says(() -> Component.translatable("hud.starhaven.oxygen", Oxygen.time(ClientState.secondsLeft(Oxygen.total(minecraft.player))))),
                () -> Component.literal(Oxygen.time(ClientState.secondsLeft(Oxygen.total(minecraft.player)))), "9:99:99"),
            Parts.gaugeRow("warning", UiColors.warn(), Component.translatable(K + "radiation"), labelW,
                new Bar(() -> Math.min(1, ClientState.radiation / 300.0), () -> ClientState.radiation >= 150 ? UiColors.bad() : UiColors.warn())
                    .says(() -> Component.translatable(K + "radiation_says", ClientState.radiation * 100 / 300)),
                () -> Component.translatable(K + "percent", ClientState.radiation * 100 / 300), "9:99:99"));
    }

    private void paintEntry(Ui ui, GuiGraphics g, Entry e, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        g.renderItem(e.icon(), x, y + 1);
        ui.text(g, e.title(), x + 19, y + 4, Math.max(0, w - 20), Ui.LINE, (e.enabled() ? Tone.NORMAL : Tone.DIM).on(UiColors.Surface.DARK), true,
            Text.HAlign.START, mx, my);
    }

    /** A top-down chart of the known places around you (north up; the scale fits the farthest of them). */
    private void drawMap(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int size = Math.min(w, h);
        if (size < 30) return;
        int ox = x + (w - size) / 2, oy = y;
        g.fill(ox, oy, ox + size, oy + size, 0xFF0A141E);
        for (int i = 1; i < 4; i++) {
            g.fill(ox + size * i / 4, oy, ox + size * i / 4 + 1, oy + size, 0xFF16283A);
            g.fill(ox, oy + size * i / 4, ox + size, oy + size * i / 4 + 1, 0xFF16283A);
        }
        var player = minecraft.player;
        var points = com.starhaven.client.stage3.Stage3Client.waypoints.getList("points", net.minecraft.nbt.Tag.TAG_COMPOUND);
        double far = 0;
        for (net.minecraft.nbt.Tag t : points) {
            var p = (CompoundTag) t;
            double d = Math.max(Math.abs(p.getInt("x") - player.getX()), Math.abs(p.getInt("z") - player.getZ()));
            if (d <= 2000) far = Math.max(far, d);
        }
        int range = 32;
        while (range < far * 1.1 && range < 1024) range *= 2;
        double scale = size / (2.0 * range);
        for (net.minecraft.nbt.Tag t : points) {
            var p = (CompoundTag) t;
            double ddx = p.getInt("x") - player.getX(), ddz = p.getInt("z") - player.getZ();
            int px = ox + size / 2 + (int) (ddx * scale), py = oy + size / 2 + (int) (ddz * scale);
            px = Math.max(ox + 2, Math.min(ox + size - 4, px));
            py = Math.max(oy + 2, Math.min(oy + size - 4, py));
            g.fill(px - 2, py - 2, px + 3, py + 3, 0xFF000000);
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | p.getInt("c"));
            if (mx >= px - 3 && mx <= px + 3 && my >= py - 3 && my <= py + 3) {
                String name = p.getString("n").isEmpty() ? Component.translatable("waypoint.starhaven." + p.getInt("k")).getString() : p.getString("n");
                ui.tooltip(Component.literal(name), mx, my);
            }
        }
        int c = ox + size / 2, cy = oy + size / 2;
        g.fill(c - 2, cy - 2, c + 3, cy + 3, 0xFF000000);
        g.fill(c - 1, cy - 1, c + 2, cy + 2, UiColors.ORANGE);
        int dim = Tone.DIM.on(UiColors.Surface.DARK);
        ui.text(g, Component.literal("N"), c - 3, oy + 2, 7, 10, dim, true, Text.HAlign.CENTER, mx, my);
        ui.text(g, Component.translatable("pda.starhaven.map_scale", range), ox + 3, oy + size - 11, size - 6, 10, dim, true, Text.HAlign.START, mx, my);
    }
}

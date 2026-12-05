package com.starhaven.client.screen;

import com.starhaven.client.ClientState;
import com.starhaven.client.UiTheme;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Personal Data Assistant: guide, discoveries, blueprints, planets and your status, in plain language. */
public class PdaScreen extends Screen {

    private static final int W = 340;
    private static final int H = 210;
    private enum Tab { GUIDE, HANDBOOK, DATABASE, BLUEPRINTS, PLANETS, MAP, STATUS }

    private record Entry(Component title, Component text, ItemStack icon, boolean enabled) {}

    private static Tab lastTab = Tab.GUIDE;
    private Tab tab = lastTab;
    private int selected;
    private int scroll;
    /** Stage 5: the detail text scrolls (mouse wheel over it) and is clipped to its panel. */
    private int textScroll, textHeight, textVisible;

    /** Handbook chapter ids (assets/starhaven/handbook.json), read once. */
    private static List<String> chapters;

    private static List<String> chapters() {
        if (chapters != null) return chapters;
        List<String> out = new ArrayList<>();
        try {
            var res = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(com.starhaven.Starhaven.id("handbook.json"));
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
    private int left, top;

    public PdaScreen() {
        super(Component.translatable("item.starhaven.pda"));
    }

    /** Opens on the Map tab. */
    public static PdaScreen map() {
        lastTab = Tab.MAP;
        return new PdaScreen();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        // Stage 5: crews (shared research, crew pads and ships) are managed on the server: open that panel
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("pda.starhaven.crew_button"),
                b -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.PanelAction(
                    com.starhaven.space.Panels.CREW, new net.minecraft.nbt.CompoundTag(), "open", "")))
            .bounds(left + W - 66, top + 4, 60, 14).build());
        // Stage 6D: the galaxy map (stars, charted routes, places, stations and pads); Esc comes back here
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("pda.starhaven.galaxy_button"),
                b -> com.starhaven.client.galaxy.GalaxyClient.open(this))
            .bounds(left + W - 174, top + 4, 50, 14).build());   // left of the audio settings button
        // Stage 7F: the Discovery Log (lifeforms, plants, geology, worlds, science); Esc comes back here
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("pda.starhaven.log_button"),
                b -> minecraft.setScreen(new com.starhaven.client.wildlife.DiscoveryLogScreen(this)))
            .bounds(left + W - 228, top + 4, 50, 14).build());
    }

    private List<Entry> entries() {
        PlayerData data = minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER);
        List<Entry> out = new ArrayList<>();
        switch (tab) {
            case HANDBOOK -> {
                for (String id : chapters()) {
                    if (!HandbookGates.visible(id)) continue;   // Stage 7D: equipment chapters wait for the material
                    out.add(new Entry(Component.translatable("handbook.starhaven." + id + ".title"),
                        Component.translatable("handbook.starhaven." + id + ".text"), new ItemStack(ModItems.PDA), true));
                }
            }
            case GUIDE -> {
                out.add(new Entry(Component.translatable("pda.starhaven.basics"), Component.translatable("pda.starhaven.basics.text"),
                    new ItemStack(ModItems.PDA), true));
                for (String id : Hints.ALL) {
                    if (!data.hasSeenHint(id)) continue;
                    out.add(new Entry(Component.translatable("hint.starhaven." + id + ".title"),
                        Component.translatable("hint.starhaven." + id + ".text"), new ItemStack(Items.PAPER), true));
                }
            }
            case DATABASE -> {
                for (Discovery d : Discoveries.ALL) {
                    boolean known = data.hasDiscovered(d.id());
                    if (d.isCreature() && !known) continue;     // lifeforms are only listed once scanned
                    // Stage 6H: nothing of an undiscovered deep-space place is listed
                    if (!known && com.starhaven.world.Planets.byId(d.where()).map(pl -> !com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, pl)).orElse(false)) continue;
                    out.add(known ? new Entry(d.title(), d.text(), new ItemStack(d.icon()), true)
                        : new Entry(Component.translatable("pda.starhaven.unknown", Component.translatable("planet.starhaven." + d.where())),
                        Component.translatable("pda.starhaven.unknown.text"), new ItemStack(Items.BARRIER), false));
                }
                // Research projects: done, or what sample they need.
                for (com.starhaven.science.Research r : com.starhaven.science.Research.values()) {
                    boolean done = data.hasDiscovered(r.id());
                    Component text = Component.empty().append(Component.translatable("research.starhaven." + r.id() + ".desc")).append("\n\n")
                        .append(done ? r.unlocks() : Component.translatable("pda.starhaven.research_needs", r.samples, r.sample().getDescription()));
                    out.add(new Entry(Component.translatable("pda.starhaven.research_entry", r.title()), text, new ItemStack(r.sample()), done));
                }
                for (String obs : new String[]{com.starhaven.science.Observatory.EARTH, com.starhaven.science.Observatory.MOON}) {
                    if (!data.hasDiscovered(obs)) continue;
                    out.add(new Entry(Component.translatable("observation.starhaven." + obs + ".title"),
                        Component.translatable("observation.starhaven." + obs + ".text"), new ItemStack(ModItems.TELESCOPE), true));
                }
            }
            case BLUEPRINTS -> {
                for (FabricatorRecipe r : FabricatorRecipes.all()) {
                    if (!r.unlocked(data.discoveries())) continue;
                    out.add(new Entry(r.result().getDescription(), Component.empty().append(r.category().title()).append(": ").append(r.description()),
                        new ItemStack(r.result()), true));
                }
            }
            case PLANETS -> {
                for (Planet p : Planets.ALL) {
                    if (!com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, p)) continue;   // Stage 6H
                    Component stats = Component.translatable("pda.starhaven.planet_stats",
                        Component.translatable(p.breathable() ? "pda.starhaven.breathable" : "pda.starhaven.vacuum"),
                        String.format("%.2f", p.gravity()), p.sunlight());
                    out.add(new Entry(p.displayName(), Component.empty().append(p.description()).append("\n\n").append(stats),
                        new ItemStack(p == Planets.MOON ? ModItems.LUNAR_REGOLITH : p.orbit() ? ModItems.STATION_KIT : Items.GRASS_BLOCK), true));
                }
            }
            case MAP -> {
                // Known places in this dimension, nearest first (nothing undiscovered is ever listed).
                var player = minecraft.player;
                List<net.minecraft.nbt.CompoundTag> points = new ArrayList<>();
                for (net.minecraft.nbt.Tag t : com.starhaven.client.stage3.Stage3Client.waypoints.getList("points", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                    points.add((net.minecraft.nbt.CompoundTag) t);
                }
                points.sort(java.util.Comparator.comparingDouble(p -> Math.pow(p.getInt("x") - player.getX(), 2) + Math.pow(p.getInt("z") - player.getZ(), 2)));
                out.add(new Entry(Component.translatable("pda.starhaven.map_here"), Component.translatable("pda.starhaven.map_here.text",
                    player.getBlockX(), player.getBlockY(), player.getBlockZ()), new ItemStack(Items.COMPASS), true));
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
                        }), true));
                }
            }
            case STATUS -> {
                int total = Oxygen.total(minecraft.player), cap = Oxygen.totalCapacity(minecraft.player);
                Component text = Component.translatable("pda.starhaven.status.text",
                    Planets.of(minecraft.level.dimension()).map(Planet::displayName).orElse(Component.literal("?")),
                    Component.translatable("hud.starhaven.air." + ClientState.air.name().toLowerCase()),
                    Component.translatable(Oxygen.wearsFullSuit(minecraft.player) ? "pda.starhaven.suit_on" : "pda.starhaven.suit_off"),
                    Oxygen.time(total), Oxygen.time(cap),
                    Discoveries.ALL.stream().filter(d -> data.hasDiscovered(d.id())).count(), Discoveries.ALL.size());
                out.add(new Entry(Component.translatable("pda.starhaven.status"), text, new ItemStack(ModItems.SPACESUIT_HELMET), true));
                var chest = minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                Component modules = Component.empty();
                for (String m : com.starhaven.survival.Suits.modules(chest)) {
                    modules = modules.copy().append("• ").append(Component.translatable("item.starhaven." + m)).append("\n");
                }
                out.add(new Entry(Component.translatable("pda.starhaven.suit"), Component.translatable("pda.starhaven.suit.text",
                    com.starhaven.survival.Suits.modules(chest).size(), com.starhaven.survival.Suits.SLOTS, modules,
                    ClientState.radiation * 100 / 300), new ItemStack(ModItems.SPACESUIT_CHESTPLATE), true));
                net.minecraft.core.BlockPos wp = minecraft.player.getAttached(ModAttachments.WAYPOINT);
                if (wp != null) {
                    out.add(new Entry(Component.translatable("pda.starhaven.waypoint"), Component.translatable("pda.starhaven.waypoint.text",
                        wp.getX(), wp.getZ()), new ItemStack(ModItems.TELESCOPE), true));
                }
            }
        }
        return out;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, W, H);
        UiTheme.title(g, font, left, top, W, title);
        Tab[] tabs = Tab.values();
        int tx = left + 6;
        for (Tab t : tabs) {
            Component name = Component.translatable("pda.starhaven.tab." + t.name().toLowerCase());
            int tw = font.width(name) + 10;
            g.fill(tx, top + 20, tx + tw, top + 33, t == tab ? UiTheme.TEAL : UiTheme.FRAME_SHADE);
            g.drawString(font, name, tx + 5, top + 23, t == tab ? 0xFFFFFFFF : UiTheme.TEXT_DARK, false);
            tx += tw + 3;
        }
        List<Entry> entries = entries();
        if (selected >= entries.size()) selected = 0;
        int lx = left + 6, ly = top + 38, lw = 120, lh = H - 44;
        UiTheme.display(g, lx, ly, lw, lh);
        int visible = (lh - 4) / 18;
        for (int i = 0; i < Math.min(visible, entries.size() - scroll); i++) {
            Entry e = entries.get(i + scroll);
            int y = ly + 3 + i * 18;
            if (i + scroll == selected) g.fill(lx + 1, y - 1, lx + lw - 1, y + 17, UiTheme.SELECTION);
            g.renderItem(e.icon(), lx + 3, y);
            g.drawString(font, UiTheme.fit(font, e.title().getString(), lw - 26), lx + 22, y + 4, e.enabled() ? UiTheme.TEXT : 0xFF5C6B78, false);
        }
        int dx = lx + lw + 6, dw = left + W - 6 - dx;
        UiTheme.display(g, dx, ly, dw, lh);
        if (entries.isEmpty()) return;
        Entry e = entries.get(selected);
        g.drawString(font, e.title(), dx + 6, ly + 6, UiTheme.CYAN, false);
        g.fill(dx + 6, ly + 17, dx + dw - 6, ly + 18, UiTheme.TEAL_DIM);
        if (tab == Tab.MAP) {
            int textEnd = UiTheme.paragraph(g, font, e.text(), dx + 6, ly + 23, dw - 12, e.enabled() ? UiTheme.TEXT : UiTheme.TEXT_DIM);
            drawMap(g, dx + 6, textEnd + 4, dw - 12, ly + lh - 6 - (textEnd + 4));
            return;
        }
        // long text is clipped to the panel and scrolls with the mouse wheel (no more text running off the screen)
        textVisible = lh - 27;
        g.enableScissor(dx + 2, ly + 21, dx + dw - 2, ly + lh - 2);
        int end = UiTheme.paragraph(g, font, e.text(), dx + 6, ly + 23 - textScroll, dw - 12, e.enabled() ? UiTheme.TEXT : UiTheme.TEXT_DIM);
        g.disableScissor();
        textHeight = end + textScroll - (ly + 23);
        if (textHeight > textVisible) {
            int barH = Math.max(10, textVisible * textVisible / textHeight);
            int barY = ly + 21 + (textVisible - barH) * textScroll / Math.max(1, textHeight - textVisible);
            g.fill(dx + dw - 4, barY, dx + dw - 2, barY + barH, UiTheme.TEAL);
        }
    }

    /** A small top-down chart of the known places around you (north up; the scale fits the farthest of them). */
    private void drawMap(GuiGraphics g, int x, int y, int w, int h) {
        if (h < 30) return;
        int size = Math.min(w, h);
        int mx = x + (w - size) / 2, my = y;
        g.fill(mx, my, mx + size, my + size, 0xFF0A141E);
        for (int i = 1; i < 4; i++) {
            g.fill(mx + size * i / 4, my, mx + size * i / 4 + 1, my + size, 0xFF16283A);
            g.fill(mx, my + size * i / 4, mx + size, my + size * i / 4 + 1, 0xFF16283A);
        }
        var player = minecraft.player;
        var points = com.starhaven.client.stage3.Stage3Client.waypoints.getList("points", net.minecraft.nbt.Tag.TAG_COMPOUND);
        // the scale fits the farthest known place (32 to 1,024 blocks to the edge), so a base close by is not one dot
        double far = 0;
        for (net.minecraft.nbt.Tag t : points) {
            var p = (net.minecraft.nbt.CompoundTag) t;
            double d = Math.max(Math.abs(p.getInt("x") - player.getX()), Math.abs(p.getInt("z") - player.getZ()));
            if (d <= 2000) far = Math.max(far, d);
        }
        int range = 32;
        while (range < far * 1.1 && range < 1024) range *= 2;
        double scale = size / (2.0 * range);
        for (net.minecraft.nbt.Tag t : points) {
            var p = (net.minecraft.nbt.CompoundTag) t;
            double ddx = p.getInt("x") - player.getX(), ddz = p.getInt("z") - player.getZ();
            int px = mx + size / 2 + (int) (ddx * scale), py = my + size / 2 + (int) (ddz * scale);
            px = Math.max(mx + 1, Math.min(mx + size - 3, px));
            py = Math.max(my + 1, Math.min(my + size - 3, py));
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | p.getInt("c"));
        }
        g.fill(mx + size / 2 - 1, my + size / 2 - 1, mx + size / 2 + 2, my + size / 2 + 2, UiTheme.ORANGE);
        g.drawString(font, "N", mx + size / 2 - 2, my + 2, UiTheme.TEXT_DIM, false);
        g.drawString(font, Component.translatable("pda.starhaven.map_scale", range), mx + 2, my + size - 9, UiTheme.TEXT_DIM, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int tx = left + 6;
        for (Tab t : Tab.values()) {
            int tw = font.width(Component.translatable("pda.starhaven.tab." + t.name().toLowerCase())) + 10;
            if (mx >= tx && mx < tx + tw && my >= top + 20 && my < top + 33) {
                tab = t;
                lastTab = t;
                selected = 0;
                scroll = 0;
                textScroll = 0;
                return true;
            }
            tx += tw + 3;
        }
        int lx = left + 6, ly = top + 38;
        if (mx >= lx && mx < lx + 120 && my >= ly) {
            int i = (int) ((my - ly - 3) / 18) + scroll;
            if (i >= 0 && i < entries().size()) {
                selected = i;
                textScroll = 0;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx > left + 6 + 120 + 6) {   // over the text panel: scroll the text
            textScroll = Math.max(0, Math.min(Math.max(0, textHeight - textVisible), textScroll - (int) (dy * 12)));
            return true;
        }
        int max = Math.max(0, entries().size() - (H - 48) / 18);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

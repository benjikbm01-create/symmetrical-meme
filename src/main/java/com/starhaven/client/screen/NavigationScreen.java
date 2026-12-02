package com.starhaven.client.screen;

import com.starhaven.Starhaven;
import com.starhaven.client.UiTheme;
import com.starhaven.space.Panels;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The navigation computer: a map of Earth, the Moon and Mars on the left (Earth, its orbit, the Moon, lunar orbit, and
 * every station you have founded), the destinations of the selected place on the right, and the journey in detail at
 * the bottom right — distance, time, fuel now / cost / after, the environment, refuelling there, and why a
 * destination is out of reach. Launch commits.
 */
public class NavigationScreen extends PanelScreen {

    private static final int W = 400, H = 236;
    private static final int MAP = 180;
    /** Width of the map's view toggle (top right of the map). */
    private static final int VIEW_BUTTON_W = 70;
    private static final ResourceLocation ICON_EARTH = Starhaven.id("textures/gui/nav_earth.png");
    private static final ResourceLocation ICON_MOON = Starhaven.id("textures/gui/nav_moon.png");
    private static final ResourceLocation ICON_MARS = Starhaven.id("textures/gui/nav_mars.png");
    private static final String[] BODIES = {"earth", "moon", "mars"};
    private static final ResourceLocation ICON_STATION = Starhaven.id("textures/gui/nav_station.png");
    private static final ResourceLocation ICON_DOCK = Starhaven.id("textures/gui/nav_dock.png");

    /** Place shown on the right (a planet id), and the chosen destination (encoded). */
    private String focus;
    private String chosen = "";
    private Button launch;
    /** The map shows the whole solar system (true) or the Earth–Moon–Mars neighbourhood (false). */
    private boolean solar;

    public NavigationScreen(CompoundTag data) {
        super(Component.translatable("screen.starhaven.navigation", data.getString("name")), Panels.NAV, data, W, H);
        focus = defaultFocus();
        solar = !inner(data.getString("here"));
    }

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

    private CompoundTag chosenOption() {
        for (Tag t : data.getList("options", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) t;
            if (o.getString("dest").equals(chosen) && o.getString("planet").equals(focus)) return o;
        }
        return null;
    }

    @Override
    protected void init() {
        super.init();
        if (chosenOption() == null) {
            List<CompoundTag> list = options(focus);
            chosen = list.isEmpty() ? "" : list.getFirst().getString("dest");
        }
        launch = addRenderableWidget(Button.builder(Component.translatable("cockpit.starhaven.launch"), b -> act("launch", chosen))
            .bounds(left + W - 84, top + H - 26, 76, 18).build());
        // Stage 6D: the galaxy map in planning mode for this ship (its real times and fuel, multi-stop plans)
        addRenderableWidget(Button.builder(Component.translatable("propulsion.starhaven.galaxy_button"),
                b -> com.starhaven.client.propulsion.PlanClient.openPlanner(this, data.getCompound("ref"), false))
            .bounds(left + W - 164, top + H - 26, 76, 18)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("propulsion.starhaven.galaxy_tip"))).build());
        addRenderableWidget(Button.builder(Component.translatable(solar ? "nav.starhaven.view_inner" : "nav.starhaven.view_solar"), b -> {
            solar = !solar;
            rebuildWidgets();
        }).bounds(mapX() + MAP - 70, mapY() + 2, 68, 12).build());
        refreshButton();
    }

    /**
     * Stage 6D: the galaxy map picked a destination (any known place, around any star): show it on the right with its
     * first route selected, as a click on the map would. The pilot still launches it.
     */
    public void selectPlace(String planetId) {
        focus = planetId;
        chosen = "";
        solar = !inner(planetId);
        if (minecraft != null) rebuildWidgets();
    }

    /** The place shown on the right (for tests and screenshots). */
    public String focus() {
        return focus;
    }

    private void refreshButton() {
        CompoundTag o = chosenOption();
        launch.active = o != null && !o.contains("problem") && data.getBoolean("landed") && data.getBoolean("seated");
        launch.setTooltip(o != null && o.contains("problem") ? net.minecraft.client.gui.components.Tooltip.create(text(o.getString("problem"))) : null);
    }

    @Override
    public void tick() {
        refreshButton();
    }

    // ------------------------------------------------------------------ map geometry

    private int mapX() { return left + 8; }

    /** Shortened texts drawn this frame, with their full wording for a tooltip: {x, y, w} → text. */
    private final java.util.List<Object[]> clipped = new java.util.ArrayList<>();
    /** Extra lines for the place under the mouse on the map (gas giants, station rules). */
    private java.util.List<Component> mapTip = java.util.List.of();

    /** Draws text shortened to the width; when it had to shorten it, hovering shows the whole line. */
    private void fitTip(GuiGraphics g, String text, int x, int y, int width, int color) {
        String shown = UiTheme.fit(font, text, width);
        g.drawString(font, shown, x, y, color, false);
        if (!shown.equals(text)) clipped.add(new Object[]{x, y, width, text});
    }

    /** Lines describing a place on the map before you click it: its name, and why you can or cannot go. */
    private java.util.List<Component> placeTip(String place) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("planet.starhaven." + place).withStyle(net.minecraft.ChatFormatting.AQUA));
        if (place.equals("jupiter_orbit")) lines.add(Component.translatable("nav.starhaven.gas_giant_jupiter").withStyle(net.minecraft.ChatFormatting.GOLD));
        if (place.equals("saturn_orbit")) lines.add(Component.translatable("nav.starhaven.gas_giant_saturn").withStyle(net.minecraft.ChatFormatting.GOLD));
        boolean orbit = Planets.byId(place).map(Planet::orbit).orElse(false);
        boolean station = data.getList("stations", Tag.TAG_COMPOUND).stream().anyMatch(t -> ((CompoundTag) t).getString("orbit").equals(place));
        if (orbit && !station && !place.equals("earth_orbit")) {
            lines.add(Component.translatable(data.getString("class").equals("wayfarer") ? "nav.starhaven.no_station_wayfarer" : "nav.starhaven.no_station_kit")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (!mapTip.isEmpty()) {
            g.renderComponentTooltip(font, mapTip, mouseX, mouseY);
            return;
        }
        for (Object[] c : clipped) {
            int x = (int) c[0], y = (int) c[1], w = (int) c[2], hh = c.length > 4 ? (int) c[4] : 9;
            if (mouseX >= x && mouseX < x + w && mouseY >= y - 1 && mouseY < y + hh) {
                g.renderTooltip(font, font.split(Component.literal((String) c[3]), 220), mouseX, mouseY);
                return;
            }
        }
    }
    private int mapY() { return top + 22; }

    private int[] bodyCentre(String body) {
        return switch (body) {
            case "earth" -> new int[]{mapX() + 58, mapY() + 112};
            case "mars" -> new int[]{mapX() + 146, mapY() + 128};
            default -> new int[]{mapX() + 128, mapY() + 46};
        };
    }

    private static String surfaceId(String body) {
        return switch (body) { case "earth" -> Planets.EARTH.id(); case "mars" -> Planets.MARS.id(); default -> Planets.MOON.id(); };
    }

    private static String orbitId(String body) {
        return switch (body) { case "earth" -> Planets.EARTH_ORBIT.id(); case "mars" -> Planets.MARS_ORBIT.id(); default -> Planets.LUNAR_ORBIT.id(); };
    }

    /** Earth, the Moon and Mars (and their orbits) are drawn on the close map; everything else on the solar map. */
    private static boolean inner(String planetId) {
        return Planets.byId(planetId).map(p -> p.system().equals("earth") || p.system().equals("mars")).orElse(true);
    }

    // ------------------------------------------------------------------ solar-system map

    /** A clickable place on the solar map: centre (map-relative), radius, colour, and the place it selects. */
    private record Spot(String place, int x, int y, int r, int colour) {}

    private static final List<Spot> SPOTS = List.of(
        new Spot("mercury", 26, 96, 3, 0xFF9C8F86),
        new Spot("venus", 44, 116, 5, 0xFFE3B96A),
        new Spot("earth", 66, 90, 5, 0xFF3D7FD1),
        new Spot("moon", 74, 82, 2, 0xFFB8BDC4),
        new Spot("mars", 88, 120, 4, 0xFFC1663B),
        new Spot("asteroid_belt", 108, 100, 6, 0xFF8D8378),
        new Spot("jupiter_orbit", 133, 84, 11, 0xFFD8A877),
        new Spot("europa", 149, 100, 2, 0xFFD9CFC0),
        new Spot("saturn_orbit", 160, 130, 9, 0xFFE5CD94),
        new Spot("titan", 147, 148, 3, 0xFFD49A4A),
        new Spot("enceladus", 172, 113, 2, 0xFFF2F6F8));

    /** Green: a route is open now; orange: known but something is missing (requirements, fuel); grey: nothing. */
    private int reach(String place) {
        List<CompoundTag> list = options(place);
        if (list.isEmpty()) return 0xFF5C6B78;
        for (CompoundTag o : list) if (!o.contains("problem")) return UiTheme.GO;
        return UiTheme.ORANGE;
    }

    private boolean visited(String place) {
        for (Tag t : data.getList("visited", Tag.TAG_STRING)) if (t.getAsString().equals(place)) return true;
        return false;
    }

    private void drawSolar(GuiGraphics g, int mouseX, int mouseY, long time) {
        int ox = mapX(), oy = mapY();
        // the Sun's edge and its glow at the left of the chart
        for (int r = 30; r > 0; r -= 3) {
            int a = (int) (0x50 * (1 - r / 30.0)) + 0x10;
            UiTheme.disc(g, ox, oy + 104, r + 8, (a << 24) | 0xFFC060);
        }
        UiTheme.disc(g, ox, oy + 104, 12, 0xFFFFE6A0);
        // orbit arcs, faint
        for (Spot s : SPOTS) {
            if (s.place().equals("moon") || s.place().equals("europa") || s.place().equals("titan") || s.place().equals("enceladus")) continue;
            int rr = s.x();
            for (int a = -40; a <= 40; a += 3) {
                double rad = Math.toRadians(a);
                int x = ox + (int) Math.round(Math.cos(rad) * rr), y = oy + 104 + (int) Math.round(Math.sin(rad) * rr * 1.1);
                if (y > oy + 18 && y < oy + MAP + 2) g.fill(x, y, x + 1, y + 1, 0xFF22384A);
            }
        }
        // the belt: a band of specks
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(-38 + i * 1.3);
            int rr = 104 + Math.floorMod(i * 7, 9);
            int x = ox + (int) Math.round(Math.cos(a) * rr), y = oy + 104 + (int) Math.round(Math.sin(a) * rr * 1.1);
            g.fill(x, y, x + 1, y + 1, 0xFF6E6458);
        }
        String hovered = null;
        for (Spot s : SPOTS) {
            int cx = ox + s.x(), cy = oy + s.y();
            boolean f = focus.equals(s.place());
            boolean hover = Math.hypot(mouseX - cx, mouseY - cy) <= s.r() + 3;
            if (hover) hovered = s.place();
            if (s.place().equals("saturn_orbit")) {   // rings
                for (int a = 0; a < 360; a += 6) {
                    double rad = Math.toRadians(a);
                    int x = cx + (int) Math.round(Math.cos(rad) * (s.r() + 6)), y = cy + (int) Math.round(Math.sin(rad) * 3);
                    g.fill(x, y, x + 1, y + 1, 0xFFB8A070);
                }
            }
            if (!s.place().equals("asteroid_belt")) {
                if (f) UiTheme.disc(g, cx, cy, s.r() + 2, UiTheme.TEAL);
                UiTheme.disc(g, cx, cy, s.r(), s.colour());
            } else if (f) {
                ring(g, cx, cy, s.r() + 2, UiTheme.TEAL);
            }
            if (s.place().equals("jupiter_orbit")) {   // cloud bands
                g.fill(cx - 9, cy - 3, cx + 10, cy - 2, 0xFFB07850);
                g.fill(cx - 10, cy + 2, cx + 11, cy + 3, 0xFFB88A60);
                g.fill(cx + 2, cy + 3, cx + 5, cy + 5, 0xFFC0503A);
            }
            // reachability and "been there" markers
            int dot = reach(s.place());
            g.fill(cx + s.r(), cy - s.r() - 2, cx + s.r() + 3, cy - s.r() + 1, dot);
            if (visited(s.place())) g.fill(cx - s.r() - 3, cy - s.r() - 2, cx - s.r(), cy - s.r() + 1, UiTheme.CYAN);
            if (f) {
                // the focused name under the body, kept inside the map
                String label = Component.translatable("planet.starhaven." + s.place()).getString();
                int w = font.width(label);
                int lx0 = Mth.clamp(cx - w / 2, ox + 3, ox + MAP - 3 - w);
                g.drawString(font, label, lx0, cy + s.r() + 4, UiTheme.CYAN, true);
            }
        }
        String here = data.getString("here");
        for (Spot s : SPOTS) {
            boolean at = s.place().equals(here) || Planets.byId(here).map(p -> !p.orbit() && Planets.orbitOf(p).id().equals(s.place())
                && SPOTS.stream().noneMatch(x -> x.place().equals(here))).orElse(false);
            if (!at) continue;
            int px = ox + s.x() - s.r() - 2, py = oy + s.y() + s.r();
            int pulse = (int) (time % 20) / 5;
            g.fill(px - 2 - pulse, py - 2 - pulse, px + 3 + pulse, py + 3 + pulse, 0x55F2922E);
            g.fill(px - 2, py - 2, px + 3, py + 3, UiTheme.ORANGE);
        }
        if (hovered != null) {
            if (!hovered.equals(focus)) {
                g.drawString(font, UiTheme.fit(font, Component.translatable("planet.starhaven." + hovered).getString(), MAP - 8), ox + 4, oy + 16, UiTheme.TEXT, false);
            }
            mapTip = placeTip(hovered);
        }
        // legend: entries laid out by their real widths, wrapping to a second line when they do not fit
        int lx = ox + 4, ly = oy + MAP - 18;
        String[] keys = {"nav.starhaven.legend_open", "nav.starhaven.legend_needs", "nav.starhaven.legend_visited"};
        int[] colours = {UiTheme.GO, UiTheme.ORANGE, UiTheme.CYAN};
        for (int i = 0; i < keys.length; i++) {
            String label = Component.translatable(keys[i]).getString();
            int w = 6 + font.width(label) + 8;
            if (lx + w > ox + MAP - 2 && lx > ox + 4) {
                lx = ox + 4;
                ly += 10;
            }
            g.fill(lx, ly + 2, lx + 3, ly + 5, colours[i]);
            g.drawString(font, label, lx + 6, ly, UiTheme.TEXT_DIM, false);
            lx += w;
        }
    }

    private int bodyRadius(String body) {
        return body.equals("earth") ? 26 : body.equals("mars") ? 16 : 13;
    }

    private int orbitRadius(String body) {
        return body.equals("earth") ? 40 : body.equals("mars") ? 24 : 25;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        clipped.clear();
        mapTip = java.util.List.of();
        long time = minecraft.level.getGameTime();
        // ---- map
        UiTheme.display(g, mapX(), mapY(), MAP, MAP + 26);
        for (int i = 0; i < 40; i++) { // stars
            int sx = mapX() + 3 + Math.floorMod(i * 73 + 11, MAP - 6), sy = mapY() + 3 + Math.floorMod(i * 41 + 7, MAP + 20);
            g.fill(sx, sy, sx + 1, sy + 1, (i % 3 == 0) ? 0xFFB8C8D8 : 0xFF5A6E80);
        }
        if (solar) {
            drawSolar(g, mouseX, mouseY, time);
        } else {
        int[] e = bodyCentre("earth"), m = bodyCentre("moon"), ma = bodyCentre("mars");
        dashedLine(g, e[0], e[1], m[0], m[1], 0xFF2B4A60);
        dashedLine(g, e[0] + 40, e[1] + 4, ma[0] - 24, ma[1], 0xFF5A3A2A);   // the long transfer to Mars
        for (String body : BODIES) {
            int[] c = bodyCentre(body);
            String orbit = orbitId(body);
            String surface = surfaceId(body);
            double md = Math.hypot(mouseX - c[0], mouseY - c[1]);
            if (md <= bodyRadius(body) + 3) mapTip = placeTip(surface);
            else if (Math.abs(md - orbitRadius(body)) <= 6) mapTip = placeTip(orbit);
            boolean orbitFocus = focus.equals(orbit), surfaceFocus = focus.equals(surface);
            ring(g, c[0], c[1], orbitRadius(body), orbitFocus ? UiTheme.TEAL : 0xFF35556B);
            UiTheme.disc(g, c[0], c[1], bodyRadius(body) + (surfaceFocus ? 2 : 0), surfaceFocus ? UiTheme.TEAL : 0xFF0A141E);
            UiTheme.disc(g, c[0], c[1], bodyRadius(body), body.equals("earth") ? 0xFF3D7FD1 : body.equals("mars") ? 0xFFC1663B : 0xFFB8BDC4);
            icon(g, body.equals("earth") ? ICON_EARTH : body.equals("mars") ? ICON_MARS : ICON_MOON, c[0], c[1], bodyRadius(body) * 2);
            // Stations on the orbit ring
            int n = 0;
            for (Tag t : data.getList("stations", Tag.TAG_COMPOUND)) {
                if (!((CompoundTag) t).getString("orbit").equals(orbit)) continue;
                double a = -0.6 + n * 0.9;
                int sx = c[0] + (int) (Math.cos(a) * orbitRadius(body)), sy = c[1] + (int) (Math.sin(a) * orbitRadius(body));
                g.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFF0A141E);
                g.fill(sx - 2, sy - 2, sx + 3, sy + 3, UiTheme.CYAN);
                icon(g, ICON_STATION, sx, sy, 10);
                n++;
            }
            g.drawCenteredString(font, Component.translatable("planet.starhaven." + surface), c[0], c[1] + bodyRadius(body) + 4,
                surfaceFocus ? UiTheme.CYAN : UiTheme.TEXT_DIM);
            g.drawCenteredString(font, Component.translatable("planet.starhaven." + orbit), c[0], c[1] - orbitRadius(body) - 10,
                orbitFocus ? UiTheme.CYAN : UiTheme.TEXT_DIM);
        }
        }
        // You are here: a pulsing marker
        String here = data.getString("here");
        if (!solar && inner(here)) Planets.byId(here).ifPresent(p -> {
            int[] c = bodyCentre(p.body());
            int r = p.orbit() ? orbitRadius(p.body()) : bodyRadius(p.body());
            int px = c[0] - (int) (r * 0.7), py = c[1] - (int) (r * 0.7);
            int pulse = (int) (time % 20) / 5;
            g.fill(px - 2 - pulse, py - 2 - pulse, px + 3 + pulse, py + 3 + pulse, 0x55F2922E);
            g.fill(px - 2, py - 2, px + 3, py + 3, UiTheme.ORANGE);
        });
        fitTip(g, Component.translatable("nav.starhaven.you_are_here",
            Component.translatable("planet.starhaven." + here)).getString(), mapX() + 4, mapY() + 170, MAP - 8, UiTheme.ORANGE);
        // the hint stops before the map's view toggle button (top right of the map)
        fitTip(g, Component.translatable("nav.starhaven.click_map").getString(), mapX() + 4, mapY() + 4, MAP - 8 - VIEW_BUTTON_W - 4, UiTheme.TEXT_DIM);

        // ---- destinations of the focused place
        int lx = mapX() + MAP + 6, ly = mapY(), lw = left + W - 8 - lx;
        UiTheme.display(g, lx, ly, lw, 90);
        g.drawString(font, Component.translatable("planet.starhaven." + focus), lx + 4, ly + 4, UiTheme.CYAN, false);
        List<CompoundTag> list = options(focus);
        if (list.isEmpty()) {
            UiTheme.paragraph(g, font, Component.translatable(focus.equals(here) ? "nav.starhaven.already_here" : "nav.starhaven.nothing_here"),
                lx + 4, ly + 18, lw - 8, UiTheme.TEXT_DIM);
        }
        for (int i = 0; i < Math.min(list.size(), 6); i++) {
            CompoundTag o = list.get(i);
            int y = ly + 16 + i * 12;
            boolean sel = o.getString("dest").equals(chosen);
            if (sel) g.fill(lx + 1, y - 1, lx + lw - 1, y + 10, UiTheme.SELECTION);
            boolean ok = !o.contains("problem");
            String kind = o.getString("kind");
            int iconColor = switch (kind) { case "DOCK" -> UiTheme.CYAN; case "NEW_STATION" -> UiTheme.TEAL; case "NO_STATION" -> 0xFF5C6B78; default -> UiTheme.GO; };
            g.fill(lx + 4, y + 2, lx + 8, y + 6, iconColor);
            fitTip(g, text(o.getString("name")).getString(), lx + 12, y, lw - 60, ok ? UiTheme.TEXT : UiTheme.TEXT_DIM);
            String fuel = kind.equals("NO_STATION") ? "—" : o.getInt("fuel") + "";
            g.drawString(font, fuel, lx + lw - 6 - font.width(fuel), y, ok ? UiTheme.TEXT : UiTheme.NO_GO, false);
        }
        // ---- journey details
        int dy = ly + 96, dh = H - 22 - 96 - 32;
        UiTheme.display(g, lx, dy, lw, dh);
        CompoundTag o = chosenOption();
        int fuelNow = data.getInt("fuel"), cap = Math.max(1, data.getInt("capacity"));
        if (o == null) {
            int ty = UiTheme.paragraph(g, font, Component.translatable("nav.starhaven.pick"), lx + 4, dy + 4, lw - 8, UiTheme.TEXT_DIM);
            // before any click: what this place is for, in a line (gas giants, stations)
            List<Component> tip = placeTip(focus);
            for (int i = 1; i < tip.size(); i++) ty = UiTheme.paragraph(g, font, tip.get(i), lx + 4, ty + 3, lw - 8, UiTheme.ORANGE);
        } else {
            int cost = o.getInt("fuel");
            int ty = dy + 4;
            fitTip(g, text(o.getString("name")).getString(), lx + 4, ty, lw - 8, UiTheme.CYAN);
            ty += 11;
            fitTip(g, Component.translatable("nav.starhaven.kind." + o.getString("kind").toLowerCase()).getString(), lx + 4, ty, lw - 8, UiTheme.TEXT_DIM);
            ty += 11;
            long km = o.getLong("km");
            String dist = km >= 1000 ? String.format("%,d km", km) : km + " km";
            fitTip(g, Component.translatable("nav.starhaven.distance_time", dist, com.starhaven.space.Travel.duration(o.getInt("ticks") + 250)).getString(),
                lx + 4, ty, lw - 8, UiTheme.TEXT);
            ty += 11;
            Planet p = Planets.byId(o.getString("planet")).orElse(Planets.EARTH);
            fitTip(g, Component.translatable(p.breathable() ? "nav.starhaven.env_air" : "nav.starhaven.env_vacuum",
                String.format("%.2f", p.gravity())).getString(), lx + 4, ty, lw - 8, p.breathable() ? UiTheme.GO : UiTheme.ORANGE);
            ty += 11;
            if (o.getInt("depot") > 0) {
                g.drawString(font, Component.translatable("nav.starhaven.depot", o.getInt("depot")), lx + 4, ty, UiTheme.CYAN, false);
                ty += 11;
            }
            if (!o.getString("kind").equals("NO_STATION")) {
                // Fuel bar: what you have, with the part this journey burns marked
                int bx = lx + 4, bw = lw - 8, by = ty + 2;
                UiTheme.bar(g, bx, by, bw, 6, fuelNow / (double) cap, UiTheme.ORANGE);
                int after = Math.max(0, fuelNow - cost);
                int x1 = bx + 1 + (int) ((bw - 2) * (after / (double) cap)), x2 = bx + 1 + (int) ((bw - 2) * Mth.clamp(fuelNow / (double) cap, 0, 1));
                g.fill(x1, by + 1, Math.max(x1, x2), by + 5, cost > fuelNow ? UiTheme.NO_GO : 0xFFFFD27A);
                ty += 11;
                fitTip(g, Component.translatable("nav.starhaven.fuel_line", fuelNow, cost, fuelNow - cost).getString(), lx + 4, ty, lw - 8,
                    cost > fuelNow ? UiTheme.NO_GO : UiTheme.TEXT);
                ty += 11;
            }
            // the reason can be long: it is clipped to the panel, and hovering the panel's lower part shows all of it
            Component why = o.contains("problem") ? text(o.getString("problem")) : o.contains("note") ? text(o.getString("note")) : null;
            if (why != null) {
                int bottom = dy + dh - 2;
                g.enableScissor(lx + 1, dy + 1, lx + lw - 1, bottom);
                int end = UiTheme.paragraph(g, font, why, lx + 4, ty, lw - 8, o.contains("problem") ? UiTheme.NO_GO : UiTheme.ORANGE);
                g.disableScissor();
                if (end > bottom) {
                    clipped.add(new Object[]{lx + 4, ty, lw - 8, why.getString(), bottom - ty});
                    g.drawString(font, "…", lx + lw - 10, bottom - 9, UiTheme.NO_GO, false);
                }
            }
        }
        // Ship line at the bottom
        // Ship line and seat reminder under the map (inside its panel, below the Earth's orbit ring)
        fitTip(g, Component.translatable("nav.starhaven.ship_line", Component.translatable("ship.starhaven." + data.getString("class")),
            fuelNow, cap, data.getInt("condition")).getString(), mapX() + 4, mapY() + 181, MAP - 8, UiTheme.TEXT_DIM);
        if (!data.getBoolean("seated")) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("cockpit.starhaven.sit_first").getString(), MAP - 8),
                mapX() + 4, mapY() + 192, UiTheme.ORANGE, false);
        }
    }

    private void icon(GuiGraphics g, ResourceLocation tex, int cx, int cy, int size) {
        if (minecraft.getResourceManager().getResource(tex).isEmpty()) return;
        g.blit(tex, cx - size / 2, cy - size / 2, 0, 0, size, size, size, size);
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int a = 0; a < 360; a += 4) {
            double rad = Math.toRadians(a);
            int x = cx + (int) Math.round(Math.cos(rad) * r), y = cy + (int) Math.round(Math.sin(rad) * r);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void dashedLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i < steps; i += 4) {
            int x = x1 + (x2 - x1) * i / steps, y = y1 + (y2 - y1) * i / steps;
            g.fill(x, y, x + 2, y + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (solar) {
            for (Spot s : SPOTS) {
                if (Math.hypot(mx - (mapX() + s.x()), my - (mapY() + s.y())) <= s.r() + 3) {
                    focus = s.place();
                    chosen = "";
                    if (inner(focus)) solar = false;   // Earth, Moon and Mars open the close map
                    rebuildWidgets();
                    return true;
                }
            }
        }
        // Map: a body selects its surface, its ring selects its orbit.
        if (!solar) for (String body : BODIES) {
            int[] c = bodyCentre(body);
            double d = Math.sqrt(Math.pow(mx - c[0], 2) + Math.pow(my - c[1], 2));
            String surface = surfaceId(body);
            String orbit = orbitId(body);
            String pick = d <= bodyRadius(body) + 3 ? surface : Math.abs(d - orbitRadius(body)) <= 6 ? orbit : null;
            if (pick != null) {
                focus = pick;
                chosen = "";
                rebuildWidgets();
                return true;
            }
        }
        int lx = mapX() + MAP + 6, ly = mapY(), lw = left + W - 8 - lx;
        List<CompoundTag> list = options(focus);
        for (int i = 0; i < Math.min(list.size(), 6); i++) {
            int y = ly + 16 + i * 12;
            if (mx >= lx && mx < lx + lw && my >= y - 1 && my < y + 11) {
                chosen = list.get(i).getString("dest");
                refreshButton();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}

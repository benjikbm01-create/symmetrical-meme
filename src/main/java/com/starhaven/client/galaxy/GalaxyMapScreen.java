package com.starhaven.client.galaxy;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starhaven.Starhaven;
import com.starhaven.client.UiTheme;
import com.starhaven.galaxy.Galaxy;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The galaxy map (Stage 6D): every star at its position in light years on a dark starfield, the current star marked,
 * charted stars glowing in their own colour with route lines from here (standard crossing time and base fuel),
 * stars an observatory can resolve shown dimmer by name, and unknown stars as faint "?" points. Drag to pan, scroll to
 * zoom, hover for a summary, click for the side panel: known places (visited ones ticked), stations and the landing
 * pads you may use there. Opened from the PDA and from the Deep-Space Observatory. No dimension ids are shown.
 */
public class GalaxyMapScreen extends Screen {

    private static final ResourceLocation GLOW = Starhaven.id("textures/gui/galaxy_glow.png");
    /** Text colours on the map's near-black sky, all at least 4.5:1 (Stage 7 text check). */
    private static final int DIM_TEXT = 0xFF7E8C9A;
    private static final int RING_TEXT = 0xFF7890A6;
    private static final int HELP_TEXT = 0xFF8AA0B4;
    /** Decorative nebulae: galaxy position (ly), radius (ly), colour. Painted behind everything, they pan and zoom. */
    private static final double[][] NEBULAE = {
        {24, 44, 52, 0x6A4FB8}, {82, 4, 36, 0x2F7FA8}, {-24, 86, 42, 0x8A3F8F}, {58, 98, 44, 0x2E5F9A}, {-12, -10, 30, 0x7A5A3A}};

    @Nullable
    private final Screen parent;
    private double cx, cy, scale = 2, fitScale = 2;
    private boolean fitted;
    private int frameX, frameY, frameW, frameH, mapX, mapY, mapW, mapH, sideX, sideW;
    @Nullable
    private Planets.Star selected;
    @Nullable
    private Planets.Star hovered;
    private boolean dragging;
    private double dragDistance;
    private int sideScroll, sideHeight;
    private boolean requested;

    public GalaxyMapScreen(@Nullable Screen parent) {
        super(Component.translatable("galaxy.starhaven.title"));
        this.parent = parent;
        this.planRef = null;
        this.planOdyssey = false;
    }

    // ------------------------------------------------------------------ Stage 6D: planning mode

    /** The ship being planned for (the screen reference of the Navigation or bridge it came from); null: the plain map. */
    @Nullable
    private final CompoundTag planRef;
    private final boolean planOdyssey;
    /** The side panel shows the plan (true) or the selected star's places (false). */
    private boolean planTab;
    private int planScroll, planHeight;
    /** Clickable areas drawn this frame ({x0, y0, x1, y1}) and what they do. */
    private final List<int[]> hits = new ArrayList<>();
    private final List<Runnable> hitActions = new ArrayList<>();
    /** Full wording of shortened texts drawn this frame: {x0, y0, x1, y1} → text. */
    private final List<Object[]> clippedTips = new ArrayList<>();

    /**
     * The map in planning mode for one ship (Stage 6D): route lines carry this ship's real crossing time and fuel, the
     * side panel lists places with their cost from here and builds a multi-stop plan, and "Go" returns to the
     * Navigation (or the bridge) with a destination selected.
     */
    public GalaxyMapScreen(@Nullable Screen parent, CompoundTag shipRef, boolean odyssey) {
        super(Component.translatable("propulsion.starhaven.planner_title"));
        this.parent = parent;
        this.planRef = shipRef.copy();
        this.planOdyssey = odyssey;
    }

    public boolean planning() {
        return planRef != null;
    }

    // ------------------------------------------------------------------ Stage 7: inside the Navigation screen's tabs

    /** Drawn inside another screen (the Navigation's Galaxy and Plan tabs) instead of on its own. */
    private boolean embedded;
    @Nullable
    private java.util.function.Consumer<Planet> onGo;

    /** Embedded mode: "Go" hands the place to {@code onGo} (the Navigation selects it) instead of closing a screen. */
    public GalaxyMapScreen embedded(java.util.function.Consumer<Planet> onGo) {
        this.embedded = true;
        this.onGo = onGo;
        return this;
    }

    /** Embedded mode: the map and its side panel fill this box (GUI pixels). */
    public void embed(int x, int y, int w, int h) {
        frameX = x;
        frameY = y;
        frameW = w;
        frameH = h;
        sideW = planning() ? Mth.clamp(w * 2 / 5, 120, 220) : Mth.clamp(w / 3, 112, 172);
        mapX = x + 1;
        mapY = y + 1;
        mapW = w - sideW - 6;
        mapH = h - 2;
        sideX = mapX + mapW + 5;
        if (!fitted && mapW > 40 && mapH > 40) fit();
    }

    /** Embedded mode: draws the map and the side panel (no frame, no title, no buttons of its own). */
    public void renderEmbedded(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hovered = null;
        hits.clear();
        hitActions.clear();
        clippedTips.clear();
        long time = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        drawMap(g, mouseX, mouseY, time + partialTick);
        if (planning()) drawPlanSide(g, mouseX, mouseY);
        else drawSide(g);
    }

    /** Embedded mode: the tooltip of the star or the shortened line under the mouse (call after everything else). */
    public void renderEmbeddedTooltip(GuiGraphics g, int mouseX, int mouseY) {
        tooltips(g, mouseX, mouseY);
    }

    /** Centres the view on the current star (the "Here" button). */
    public void centreHere() {
        centreOn(here());
    }

    /** The whole known galaxy in view (the "Fit" button). */
    public void fitView() {
        fit();
    }

    // ------------------------------------------------------------------ layout and view

    @Override
    protected void init() {
        if (embedded) {
            if (!requested) {
                requested = true;
                GalaxyClient.request();
                if (planning()) {
                    com.starhaven.client.propulsion.PlanClient.info = new CompoundTag();
                    com.starhaven.client.propulsion.PlanClient.request(planRef, null);
                }
            }
            return;
        }
        frameX = 4;
        frameY = 4;
        frameW = width - 8;
        frameH = height - 8;
        sideW = planning() ? Mth.clamp(width * 2 / 5, 150, 220) : Mth.clamp(width / 3, 112, 172);
        mapX = frameX + 5;
        mapY = frameY + 20;
        mapW = frameW - 10 - sideW - 4;
        mapH = frameH - 20 - 5;
        sideX = mapX + mapW + 4;
        int bx = frameX + frameW - 5;
        for (String key : new String[]{"gui.done", "galaxy.starhaven.here", "galaxy.starhaven.fit"}) {
            Component label = Component.translatable(key);
            int bw = Math.max(32, font.width(label) + 10);
            bx -= bw;
            Button b = Button.builder(label, btn -> {
                switch (key) {
                    case "gui.done" -> onClose();
                    case "galaxy.starhaven.here" -> centreOn(here());
                    default -> fit();
                }
            }).bounds(bx, frameY + 3, bw, 13).build();
            addRenderableWidget(b);
            bx -= 3;
        }
        if (!fitted) fit();
        if (!requested) {
            requested = true;
            GalaxyClient.request();
            if (planning()) {
                com.starhaven.client.propulsion.PlanClient.info = new CompoundTag();
                com.starhaven.client.propulsion.PlanClient.request(planRef, null);
            }
        }
    }

    /** The whole known galaxy in view. */
    private void fit() {
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Planets.Star s : Planets.STARS) {
            minX = Math.min(minX, s.x());
            maxX = Math.max(maxX, s.x());
            minY = Math.min(minY, s.y());
            maxY = Math.max(maxY, s.y());
        }
        double margin = 10;
        // keep the stars clear of the help line (top) and the legend (bottom), with room for their labels
        int top = 16, bottom = legendHeight() + 16;
        double usableH = Math.max(40, mapH - top - bottom);
        fitScale = Math.min((mapW - 24) / (maxX - minX + 2 * margin), usableH / (maxY - minY + 2 * margin));
        scale = fitScale;
        cx = (minX + maxX) / 2;
        // the usable band's centre lies (top - bottom) / 2 px off the map's centre: shift the view so the stars sit in it
        cy = (minY + maxY) / 2 + ((top - bottom) / 2.0) / scale;
        fitted = true;
    }

    private void centreOn(Planets.Star s) {
        cx = s.x();
        cy = s.y();
        scale = Math.max(scale, fitScale * 1.6);
    }

    private int sx(double x) {
        return (int) Math.round(mapX + mapW / 2.0 + (x - cx) * scale);
    }

    private int sy(double y) {
        return (int) Math.round(mapY + mapH / 2.0 - (y - cy) * scale);
    }

    private boolean inMap(double mx, double my) {
        return mx >= mapX && mx < mapX + mapW && my >= mapY && my < mapY + mapH;
    }

    // ------------------------------------------------------------------ what the player knows

    /** Where the player is: the server's answer (it knows vessels), else the client's own dimension. */
    private Planet herePlace() {
        if (planning() && plan().contains("here")) return Planets.byId(plan().getString("here")).orElse(Planets.EARTH);   // the ship's place
        if (GalaxyClient.fresh && GalaxyClient.info.contains("here")) {
            return Planets.byId(GalaxyClient.info.getString("here")).orElse(Planets.EARTH);
        }
        return minecraft.level == null ? Planets.EARTH : Planets.of(minecraft.level.dimension()).orElse(Planets.EARTH);
    }

    private Planets.Star here() {
        return Planets.star(herePlace());
    }

    private enum Known { CHARTED, RESOLVABLE, UNKNOWN }

    private Known known(Planets.Star s) {
        if (Galaxy.charted(minecraft.player, s) || s.equals(here())) return Known.CHARTED;
        return Galaxy.resolvable(minecraft.player, s) ? Known.RESOLVABLE : Known.UNKNOWN;
    }

    private Component name(Planets.Star s) {
        return known(s) == Known.UNKNOWN ? Component.translatable("galaxy.starhaven.unknown") : s.displayName();
    }

    private Component statusOf(Planets.Star s) {
        if (s.equals(Planets.SOL)) return Component.translatable("galaxy.starhaven.status.home");
        return switch (known(s)) {
            case CHARTED -> Component.translatable("galaxy.starhaven.status.charted");
            case RESOLVABLE -> s.equals(Planets.HALCYON_STAR) && !Galaxy.charted(minecraft.player, s)
                ? Component.translatable("galaxy.starhaven.status.halcyon") : Component.translatable("galaxy.starhaven.status.resolvable");
            case UNKNOWN -> Component.translatable("galaxy.starhaven.status.unknown",
                SurveyTargets.forStar(s.id()).map(t -> Component.translatable(t.needsKey())).orElse(Component.literal("?")));
        };
    }

    private Component crossing(Planets.Star from, Planets.Star to) {
        CompoundTag reach = planning() && from.equals(here()) ? starReach(to) : null;
        if (reach != null) return shipFigures(reach);
        return Component.translatable("galaxy.starhaven.crossing", Travel.duration(Galaxy.crossingTicks(from, to)),
            String.format("%,d", Galaxy.crossingFuel(from, to)));
    }

    private static String ly(double v) {
        return v < 10 ? String.format("%.1f", v) : String.format("%.0f", v);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, frameX, frameY, frameW, frameH);
        UiTheme.title(g, font, frameX, frameY, Math.max(60, font.width(title) + 20), title);
        hovered = null;
        hits.clear();
        hitActions.clear();
        clippedTips.clear();
        long time = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        drawMap(g, mouseX, mouseY, time + partialTick);
        if (planning()) drawPlanSide(g, mouseX, mouseY);
        else drawSide(g);
    }

    /** Text boxes placed on the map this frame: a label that would overlap one of them (or leave the map) is left out. */
    private final List<int[]> mapLabels = new ArrayList<>();

    /** Claims room for a label of this size at (x, y) on the map; false (draw nothing) if it would overlap or stick out. */
    private boolean claim(int x, int y, int w, int h) {
        if (x < mapX + 1 || y < mapY + 1 || x + w > mapX + mapW - 1 || y + h > mapY + mapH - 1) return false;
        for (int[] r : mapLabels) if (x < r[2] && r[0] < x + w && y < r[3] && r[1] < y + h) return false;
        mapLabels.add(new int[]{x, y, x + w, y + h});
        return true;
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY, float time) {
        UiTheme.display(g, mapX - 1, mapY - 1, mapW + 2, mapH + 2);
        com.starhaven.client.ui.Ui.scissor(g, mapX, mapY, mapX + mapW, mapY + mapH);
        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xFF04070D);
        g.flush();
        mapLabels.clear();
        // the help line, the legend and the scale bar own their corners: labels keep clear of them
        String help = UiTheme.fit(font, Component.translatable("galaxy.starhaven.help").getString(), mapW - 8);
        mapLabels.add(new int[]{mapX + 3, mapY + 3, mapX + 5 + font.width(help), mapY + 14});
        int[][] lay = legendLayout();
        int lines = lay[1][LEGEND.length - 1] / 10 + 1;
        int legendW = 0;
        for (int i = 0; i < LEGEND.length; i++) legendW = Math.max(legendW, lay[0][i] + 10 + font.width(Component.translatable(LEGEND[i])));
        mapLabels.add(new int[]{mapX + 1, mapY + mapH - 6 - lines * 10, mapX + 8 + legendW, mapY + mapH});
        mapLabels.add(new int[]{mapX + mapW - 70, mapY + mapH - 20, mapX + mapW, mapY + mapH});
        // nebulae (soft, additive)
        for (double[] n : NEBULAE) {
            glow(g, sx(n[0]), sy(n[1]), (int) (n[2] * 2 * scale), (int) n[3], 0.22f);
        }
        drawStarfield(g);
        Planets.Star here = here();
        // distance rings around the current star, every 25 ly
        int hx = sx(here.x()), hy = sy(here.y());
        for (int r = 25; r <= 150; r += 25) {
            int pr = (int) Math.round(r * scale);
            if (pr < 18) continue;
            int n = Math.max(24, (int) (2 * Math.PI * pr / 5));
            for (int k = 0; k < n; k++) {
                double a = 2 * Math.PI * k / n;
                int x = hx + (int) Math.round(Math.cos(a) * pr), y = hy + (int) Math.round(Math.sin(a) * pr);
                g.fill(x, y, x + 1, y + 1, 0xFF1C3044);
            }
        }
        // route lines from here to every charted star (their labels come later, where they fit)
        for (Planets.Star s : Planets.STARS) {
            if (s.equals(here) || known(s) != Known.CHARTED) continue;
            CompoundTag reach = planning() ? starReach(s) : null;
            boolean blocked = reach != null && reach.contains("problem");
            dashedLine(g, hx, hy, sx(s.x()), sy(s.y()), blocked ? 0xFFB8742E : 0xFF3FB6C0, (int) (time / 2));
        }
        if (planning()) drawPlanPath(g);
        g.flush();
        // glows first (additive), then cores, markers and labels on top
        for (Planets.Star s : Planets.STARS) {
            int x = sx(s.x()), y = sy(s.y());
            switch (known(s)) {
                case CHARTED -> {
                    float pulse = 0.85f + 0.15f * Mth.sin(time / 14f + s.id().hashCode());
                    glow(g, x, y, (int) (40 * pulse), s.colour(), 0.95f);
                    glow(g, x, y, 14, s.colour(), 0.9f);
                }
                case RESOLVABLE -> glow(g, x, y, 22, s.colour(), 0.45f);
                case UNKNOWN -> glow(g, x, y, 12, 0x8494A8, 0.35f);
            }
        }
        for (Planets.Star s : Planets.STARS) {
            int x = sx(s.x()), y = sy(s.y());
            Known k = known(s);
            boolean hover = inMap(mouseX, mouseY) && Math.hypot(mouseX - x, mouseY - y) <= 9 && !dragging;
            if (hover) hovered = s;
            int colour = 0xFF000000 | s.colour();
            if (k == Known.CHARTED) {
                UiTheme.disc(g, x, y, 3, colour);
                UiTheme.disc(g, x, y, 1, 0xFFFFFFFF);
                placeDots(g, s, x, y);
            } else if (k == Known.RESOLVABLE) {
                UiTheme.disc(g, x, y, 2, blend(colour, 0xFF10202F, 0.35f));
                g.fill(x, y, x + 1, y + 1, 0xFFE9F3F6);
            } else {
                g.fill(x, y, x + 1, y + 1, 0xFF8C9AAC);
            }
            if (s.equals(here)) {
                int pulse = (int) (time % 24) / 6;
                ring(g, x, y, 7 + pulse, 0x88F2922E);
                ring(g, x, y, 6, UiTheme.ORANGE);
            }
            if (s.equals(selected)) brackets(g, x, y, 10, UiTheme.TEAL);
            else if (hover) brackets(g, x, y, 10, 0xFF5E7A90);
        }
        // star names, most important first: here, the selected star, the hovered one, charted, resolvable, unknown
        List<Planets.Star> order = new ArrayList<>(Planets.STARS);
        order.sort(java.util.Comparator.comparingInt(s -> s.equals(here) ? 0 : s.equals(selected) ? 1 : s.equals(hovered) ? 2
            : known(s) == Known.CHARTED ? 3 : known(s) == Known.RESOLVABLE ? 4 : 5));
        for (Planets.Star s : order) {
            int x = sx(s.x()), y = sy(s.y());
            Known k = known(s);
            String label = k == Known.UNKNOWN ? "?" : s.displayName().getString();
            int lw = font.width(label);
            int lx = Mth.clamp(x - lw / 2, mapX + 2, mapX + mapW - 2 - lw);
            // the current star's name is orange (with the pulsing ring and the legend's "you"); no extra label to collide
            int labelColour = s.equals(here) ? UiTheme.ORANGE : k == Known.CHARTED ? UiTheme.TEXT : k == Known.RESOLVABLE ? UiTheme.TEXT_DIM : DIM_TEXT;
            if (claim(lx - 1, y + 8, lw + 2, 10)) g.drawString(font, label, lx, y + 9, labelColour, true);
        }
        if (planning()) drawPlanNumbers(g);
        // route labels (standard crossing time and base fuel; planning: this ship's own) where there is room
        for (Planets.Star s : Planets.STARS) {
            if (s.equals(here) || known(s) != Known.CHARTED) continue;
            int x2 = sx(s.x()), y2 = sy(s.y());
            CompoundTag reach = planning() ? starReach(s) : null;
            boolean blocked = reach != null && reach.contains("problem");
            Component label = reach != null
                ? Component.translatable("galaxy.starhaven.route_label", Travel.duration(reach.getInt("ticks")), String.format("%,d", reach.getInt("fuel")))
                : Component.translatable("galaxy.starhaven.route_label", Travel.duration(Galaxy.crossingTicks(here, s)),
                    String.format("%,d", Galaxy.crossingFuel(here, s)));
            int lw = font.width(label);
            double len = Math.hypot(x2 - hx, y2 - hy);
            if (len > lw + 14) {
                int mx = (hx + x2) / 2 - lw / 2, my = (hy + y2) / 2 - 4;
                if (claim(mx - 2, my - 2, lw + 4, 12)) {
                    g.fill(mx - 2, my - 2, mx + lw + 2, my + 10, 0xE0081420);
                    g.drawString(font, label, mx, my, blocked ? UiTheme.ORANGE : 0xFF8FDCE4, false);
                }
            }
        }
        // distance ring labels last: decoration, only where nothing else is
        for (int r = 25; r <= 150; r += 25) {
            int pr = (int) Math.round(r * scale);
            if (pr < 18) continue;
            String label = Component.translatable("galaxy.starhaven.ring", r).getString();
            int lw = font.width(label);
            if (claim(hx - lw / 2 - 1, hy - pr - 11, lw + 2, 10)) g.drawString(font, label, hx - lw / 2, hy - pr - 10, RING_TEXT, false);
        }
        // help line, legend and scale bar
        g.drawString(font, help, mapX + 4, mapY + 4, HELP_TEXT, false);
        drawLegend(g);
        drawScaleBar(g);
        g.disableScissor();
    }

    /** Known worlds of a charted star as tiny moons on an arc above it (clear of its name): cyan where you have been. */
    private void placeDots(GuiGraphics g, Planets.Star s, int x, int y) {
        List<Planet> places = Planets.aroundStar(s).stream().filter(p -> !p.orbit() || deepSpaceShown(p)).toList();   // Stage 6H
        int n = places.size();
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(n == 1 ? 270 : 200 + 140.0 * i / (n - 1));
            int px = x + (int) Math.round(Math.cos(a) * 11), py = y + (int) Math.round(Math.sin(a) * 11);
            boolean been = Galaxy.visited(minecraft.player, places.get(i));
            g.fill(px - 1, py - 1, px + 1, py + 1, been ? UiTheme.CYAN : 0xFF7A8EA3);
        }
    }

    /** Stage 6H: a deep-space place shows (as a moon dot and in the lists) once the player has discovered it. */
    private boolean deepSpaceShown(Planet p) {
        return com.starhaven.deepspace.DeepSpacePlaces.isDeepSpace(p) && com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, p);
    }

    /** Stage 6H: every ordinary place, and the deep-space places the player has discovered. */
    private boolean listed(Planet p) {
        return com.starhaven.deepspace.DeepSpacePlaces.visibleTo(minecraft.player, p);
    }

    /** A deterministic field of faint background stars that drifts slowly as you pan (parallax). */
    private void drawStarfield(GuiGraphics g) {
        int tile = 192;
        int ox = Math.floorMod((int) Math.round(-cx * scale * 0.3), tile), oy = Math.floorMod((int) Math.round(cy * scale * 0.3), tile);
        for (int tx = mapX - tile + ox; tx < mapX + mapW; tx += tile) {
            for (int ty = mapY - tile + oy; ty < mapY + mapH; ty += tile) {
                for (int i = 0; i < 90; i++) {
                    int h = hash(i * 7919 + 17);
                    int x = tx + (h & 0xFF) % tile, y = ty + ((h >>> 8) & 0xFF) % tile;
                    if (x < mapX || y < mapY || x >= mapX + mapW || y >= mapY + mapH) continue;
                    int b = 0x30 + ((h >>> 16) & 0x5F);
                    int tint = (h >>> 24) % 3;
                    int c = tint == 0 ? (b << 16) | (b << 8) | Math.min(255, b + 40) : tint == 1 ? (b << 16) | (b << 8) | b
                        : (Math.min(255, b + 30) << 16) | (b << 8) | (b - 10);
                    int size = (h >>> 28) == 0 ? 2 : 1;
                    g.fill(x, y, x + size, y + size, 0xFF000000 | c);
                }
            }
        }
    }

    private static int hash(int v) {
        v ^= v >>> 16;
        v *= 0x7feb352d;
        v ^= v >>> 15;
        v *= 0x846ca68b;
        v ^= v >>> 16;
        return v;
    }

    private static final String[] LEGEND = {"galaxy.starhaven.legend.charted", "galaxy.starhaven.legend.uncharted",
        "galaxy.starhaven.legend.unknown", "galaxy.starhaven.legend.route", "galaxy.starhaven.legend.visited", "galaxy.starhaven.legend.here"};

    /** Legend entries laid out by their real widths, wrapping before the scale bar: {x..., y...} per entry. */
    private int[][] legendLayout() {
        int lx = 0, ly = 0, maxW = mapW - 70;
        int[] xs = new int[LEGEND.length], ys = new int[LEGEND.length];
        for (int i = 0; i < LEGEND.length; i++) {
            int w = 10 + font.width(Component.translatable(LEGEND[i])) + 8;
            if (lx + w > maxW && lx > 0) {
                lx = 0;
                ly += 10;
            }
            xs[i] = lx;
            ys[i] = ly;
            lx += w;
        }
        return new int[][]{xs, ys};
    }

    private int legendHeight() {
        int[][] l = legendLayout();
        return (l[1][LEGEND.length - 1] / 10 + 1) * 10 + 4;
    }

    private void drawLegend(GuiGraphics g) {
        String[] keys = LEGEND;
        int[][] layout = legendLayout();
        int[] xs = layout[0], ys = layout[1];
        int lines = ys[keys.length - 1] / 10 + 1;
        int bx = mapX + 3, by = mapY + mapH - 3 - lines * 10 - 2;
        int bw = 0;
        for (int i = 0; i < keys.length; i++) bw = Math.max(bw, xs[i] + 10 + font.width(Component.translatable(keys[i])));
        g.fill(bx - 1, by - 2, bx + bw + 3, by + lines * 10 + 1, 0xE0081420);
        for (int i = 0; i < keys.length; i++) {
            int x = bx + 1 + xs[i], y = by + ys[i];
            switch (i) {
                case 0 -> { UiTheme.disc(g, x + 3, y + 4, 2, 0xFFF6C98A); g.fill(x + 3, y + 4, x + 4, y + 5, 0xFFFFFFFF); }
                case 1 -> UiTheme.disc(g, x + 3, y + 4, 2, 0xFF5E7080);
                case 2 -> g.drawString(font, "?", x + 1, y, DIM_TEXT, false);
                case 3 -> { g.fill(x, y + 4, x + 2, y + 5, 0xFF3FB6C0); g.fill(x + 4, y + 4, x + 6, y + 5, 0xFF3FB6C0); }
                case 4 -> g.fill(x + 2, y + 3, x + 4, y + 5, UiTheme.CYAN);
                default -> ring(g, x + 3, y + 4, 3, UiTheme.ORANGE);
            }
            g.drawString(font, Component.translatable(keys[i]), x + 10, y, UiTheme.TEXT_DIM, false);
        }
    }

    private void drawScaleBar(GuiGraphics g) {
        int[] nice = {5, 10, 20, 25, 50, 100, 200};
        int lyv = nice[nice.length - 1];
        for (int v : nice) {
            if (v * scale >= 30) {
                lyv = v;
                break;
            }
        }
        int px = (int) Math.round(lyv * scale);
        int x1 = mapX + mapW - 6, x0 = x1 - px, y = mapY + mapH - 6;
        g.fill(x0, y, x1, y + 1, UiTheme.TEXT_DIM);
        g.fill(x0, y - 3, x0 + 1, y + 1, UiTheme.TEXT_DIM);
        g.fill(x1 - 1, y - 3, x1, y + 1, UiTheme.TEXT_DIM);
        String label = Component.translatable("galaxy.starhaven.ring", lyv).getString();
        g.drawString(font, label, x1 - font.width(label), y - 12, UiTheme.TEXT_DIM, false);
    }

    /** The side panel: everything known about the selected star (or the current one). */
    private void drawSide(GuiGraphics g) {
        UiTheme.display(g, sideX, mapY - 1, sideW, mapH + 2);
        Planets.Star s = selected != null ? selected : here();
        Planets.Star here = here();
        Known k = known(s);
        int x = sideX + 5, w = sideW - 10, top = mapY + 3;
        com.starhaven.client.ui.Ui.scissor(g, sideX + 1, mapY, sideX + sideW - 1, mapY + mapH);
        UiTheme.band(mapY, mapY + mapH);
        int y = top - sideScroll;
        UiTheme.disc(g, x + 3, y + 4, 3, k == Known.UNKNOWN ? 0xFF5E7080 : 0xFF000000 | s.colour());
        side(g, UiTheme.fit(font, name(s).getString(), w - 10), x + 10, y, UiTheme.CYAN, false);
        y += 11;
        g.fill(x, y, x + w, y + 1, UiTheme.TEAL_DIM);
        y += 4;
        y = UiTheme.paragraph(g, font, statusOf(s), x, y, w, k == Known.CHARTED ? UiTheme.GO : k == Known.RESOLVABLE ? UiTheme.ORANGE : UiTheme.TEXT_DIM);
        if (s.equals(here)) {
            y = UiTheme.paragraph(g, font, Component.translatable("galaxy.starhaven.you_are_at", herePlace().displayName()), x, y + 2, w, UiTheme.ORANGE);
            if (GalaxyClient.fresh && GalaxyClient.info.getBoolean("transit")) {
                y = UiTheme.paragraph(g, font, Component.translatable("galaxy.starhaven.in_transit"), x, y, w, UiTheme.TEXT_DIM);
            }
        } else {
            y = UiTheme.paragraph(g, font, Component.translatable("galaxy.starhaven.distance", ly(here.lightYearsTo(s)), here.displayName()),
                x, y + 2, w, UiTheme.TEXT);
            if (k == Known.CHARTED) y = UiTheme.paragraph(g, font, crossing(here, s), x, y, w, UiTheme.TEXT);
        }
        if (k == Known.CHARTED) {
            y = header(g, "galaxy.starhaven.places", x, y + 4, w);
            List<Planet> places = Planets.aroundStar(s).stream().filter(this::listed).toList();   // Stage 6H
            if (places.isEmpty()) y = UiTheme.paragraph(g, font, Component.translatable("galaxy.starhaven.no_places"), x, y, w, UiTheme.TEXT_DIM);
            Planet at = herePlace();
            for (Planet p : places) {
                boolean been = Galaxy.visited(minecraft.player, p);
                String line = (p.equals(at) ? "▶ " : "• ") + p.displayName().getString();
                side(g, UiTheme.fit(font, line, w - 12), x, y, p.equals(at) ? UiTheme.ORANGE : been ? UiTheme.TEXT : UiTheme.TEXT_DIM, false);
                if (been) side(g, "✓", x + w - 7, y, UiTheme.CYAN, false);
                y += 10;
            }
            y = header(g, "galaxy.starhaven.stations", x, y + 4, w);
            y = serverList(g, "stations", s, x, y, w, true);
            y = header(g, "galaxy.starhaven.docks", x, y + 4, w);
            y = serverList(g, "docks", s, x, y, w, false);
        }
        sideHeight = y + sideScroll - top;
        UiTheme.noBand();
        g.disableScissor();
        int visible = mapH - 6;
        if (sideHeight > visible) {
            int barH = Math.max(10, visible * visible / sideHeight);
            int barY = mapY + 2 + (visible - barH) * sideScroll / Math.max(1, sideHeight - visible);
            g.fill(sideX + sideW - 3, barY, sideX + sideW - 1, barY + barH, UiTheme.TEAL);
        }
    }

    /** Side-panel text: drawn only when the whole line is inside the panel's visible band (never cut in half). */
    private void side(GuiGraphics g, String text, int x, int y, int colour, boolean shadow) {
        if (UiTheme.lineVisible(y)) g.drawString(font, text, x, y, colour, shadow);
    }

    private void side(GuiGraphics g, Component text, int x, int y, int colour, boolean shadow) {
        if (UiTheme.lineVisible(y)) g.drawString(font, text, x, y, colour, shadow);
    }

    private int header(GuiGraphics g, String key, int x, int y, int w) {
        side(g, UiTheme.fit(font, Component.translatable(key).getString(), w), x, y, UiTheme.TEAL, false);
        return y + 11;
    }

    /** Stations ({orbit}) or pads ({planet}) around a star, from the server's answer. */
    private int serverList(GuiGraphics g, String list, Planets.Star s, int x, int y, int w, boolean stations) {
        if (!GalaxyClient.fresh) {
            side(g, UiTheme.fit(font, Component.translatable("galaxy.starhaven.loading").getString(), w), x, y, UiTheme.TEXT_DIM, false);
            return y + 10;
        }
        int n = 0;
        for (Tag t : GalaxyClient.info.getList(list, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Planet p = Planets.byId(c.getString(stations ? "orbit" : "planet")).orElse(null);
            if (p == null || !Planets.star(p).equals(s)) continue;
            String name = stations ? c.getString("name") : (c.getString("station").isEmpty() ? c.getString("name")
                : c.getString("station") + " — " + c.getString("name"));
            side(g, UiTheme.fit(font, "• " + name, w), x, y, UiTheme.TEXT, false);
            y += 10;
            side(g, UiTheme.fit(font, "  " + p.displayName().getString(), w), x, y, UiTheme.TEXT_DIM, false);
            y += 10;
            n++;
        }
        if (n == 0) {
            side(g, UiTheme.fit(font, Component.translatable("galaxy.starhaven.none").getString(), w), x, y, UiTheme.TEXT_DIM, false);
            y += 10;
        }
        return y;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        tooltips(g, mouseX, mouseY);
    }

    private void tooltips(GuiGraphics g, int mouseX, int mouseY) {
        for (Object[] c : clippedTips) {   // planning: full wording of a shortened line
            if (mouseX >= (int) c[0] && mouseX < (int) c[2] && mouseY >= (int) c[1] && mouseY < (int) c[3]) {
                g.renderTooltip(font, font.split(Component.literal((String) c[4]), 220), mouseX, mouseY);
                return;
            }
        }
        if (hovered != null && !dragging) {
            Planets.Star s = hovered, here = here();
            List<Component> tip = new ArrayList<>();
            tip.add(name(s).copy().withStyle(st -> st.withColor(known(s) == Known.UNKNOWN ? 0x8C9AAC : s.colour())));
            tip.add(statusOf(s));
            if (!s.equals(here)) {
                tip.add(Component.translatable("galaxy.starhaven.distance", ly(here.lightYearsTo(s)), here.displayName()));
                if (known(s) == Known.CHARTED) tip.add(crossing(here, s));
            } else {
                tip.add(Component.translatable("galaxy.starhaven.you_are_at", herePlace().displayName()));
            }
            if (known(s) == Known.CHARTED) {
                List<Planet> places = Planets.aroundStar(s).stream().filter(this::listed).toList();   // Stage 6H
                long been = places.stream().filter(p -> Galaxy.visited(minecraft.player, p)).count();
                tip.add(places.isEmpty() ? Component.translatable("galaxy.starhaven.no_places")
                    : Component.translatable("galaxy.starhaven.places_count", places.size(), been));
            }
            tip.add(Component.translatable("galaxy.starhaven.click").withStyle(st -> st.withColor(0x92A9B8)));
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tip) lines.addAll(font.split(c, 190));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------ drawing helpers

    private void glow(GuiGraphics g, int x, int y, int size, int rgb, float alpha) {
        if (size < 2 || x + size / 2 < mapX || y + size / 2 < mapY || x - size / 2 > mapX + mapW || y - size / 2 > mapY + mapH) return;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        g.setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
        g.blit(GLOW, x - size / 2, y - size / 2, size, size, 0, 0, 64, 64, 64, 64);
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static int blend(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * t + ((b >> 16) & 0xFF) * (1 - t));
        int gg = (int) (((a >> 8) & 0xFF) * t + ((b >> 8) & 0xFF) * (1 - t));
        int bb = (int) ((a & 0xFF) * t + (b & 0xFF) * (1 - t));
        return 0xFF000000 | (r << 16) | (gg << 8) | bb;
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        int n = Math.max(16, r * 6);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void brackets(GuiGraphics g, int x, int y, int r, int c) {
        for (int sxn : new int[]{-1, 1}) {
            for (int syn : new int[]{-1, 1}) {
                int px = x + sxn * r, py = y + syn * r;
                g.fill(Math.min(px, px - sxn * 3), py, Math.max(px, px - sxn * 3) + 1, py + 1, c);
                g.fill(px, Math.min(py, py - syn * 3), px + 1, Math.max(py, py - syn * 3) + 1, c);
            }
        }
    }

    /** A dashed line whose dashes crawl from the first point to the second (the direction of travel). */
    private static void dashedLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color, int phase) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        for (int i = 0; i < steps; i++) {
            if (Math.floorMod(i - phase, 6) >= 3) continue;
            int x = x1 + (x2 - x1) * i / steps, y = y1 + (y2 - y1) * i / steps;
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0) {
            for (int i = 0; i < hits.size(); i++) {
                int[] h = hits.get(i);
                if (mx >= h[0] && mx < h[2] && my >= h[1] && my < h[3]) {
                    click();
                    hitActions.get(i).run();
                    return true;
                }
            }
        }
        if (button == 0 && inMap(mx, my)) {
            dragging = true;
            dragDistance = 0;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            cx -= dx / scale;
            cy += dy / scale;
            dragDistance += Math.abs(dx) + Math.abs(dy);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging) {
            dragging = false;
            if (dragDistance < 3) {
                Planets.Star pick = null;
                double best = 10;
                for (Planets.Star s : Planets.STARS) {
                    double d = Math.hypot(mx - sx(s.x()), my - sy(s.y()));
                    if (d < best) {
                        best = d;
                        pick = s;
                    }
                }
                if (pick != null) {
                    selected = pick;
                    sideScroll = 0;
                    minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                }
            }
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (inMap(mx, my)) {
            double ox = mx - (mapX + mapW / 2.0), oy = my - (mapY + mapH / 2.0);
            double gx = cx + ox / scale, gy = cy - oy / scale;
            scale = Mth.clamp(scale * Math.pow(1.2, dy), fitScale * 0.5, 14);
            cx = gx - ox / scale;
            cy = gy + oy / scale;
            return true;
        }
        if (mx >= sideX && mx < sideX + sideW) {
            if (planning()) {
                int visible = mapH - (embedded ? 4 : 17) - (planTab ? 2 + 13 * planButtonRows() : 2);
                planScroll = Mth.clamp(planScroll - (int) (dy * 12), 0, Math.max(0, planHeight - visible));
                return true;
            }
            sideScroll = Mth.clamp(sideScroll - (int) (dy * 12), 0, Math.max(0, sideHeight - (mapH - 6)));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        double step = 24 / scale;
        switch (key) {
            case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT -> cx -= step;
            case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT -> cx += step;
            case org.lwjgl.glfw.GLFW.GLFW_KEY_UP -> cy += step;
            case org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN -> cy -= step;
            default -> {
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Where a star is drawn now (GUI coordinates), e.g. to point at it. */
    public int[] screenPos(Planets.Star s) {
        return new int[]{sx(s.x()), sy(s.y())};
    }

    /** For tests and screenshots: select a star as a click would. */
    public void select(@Nullable Planets.Star star) {
        selected = star;
        sideScroll = 0;
        planScroll = 0;
    }

    // ------------------------------------------------------------------ Stage 6D: planning mode (figures from the server)

    private static CompoundTag plan() {
        return com.starhaven.client.propulsion.PlanClient.info;
    }

    private static boolean planReady() {
        return plan().getBoolean("ok");
    }

    /** This ship's figures to a star (its first orbit), or null if not known (yet). */
    @Nullable
    private CompoundTag starReach(Planets.Star s) {
        for (Tag t : plan().getList("stars", Tag.TAG_COMPOUND)) if (((CompoundTag) t).getString("star").equals(s.id())) return (CompoundTag) t;
        return null;
    }

    @Nullable
    private CompoundTag placeReach(Planet p) {
        for (Tag t : plan().getList("places", Tag.TAG_COMPOUND)) if (((CompoundTag) t).getString("id").equals(p.id())) return (CompoundTag) t;
        return null;
    }

    private Component json(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, minecraft.level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    /** "This ship: 16 m 0 s · 1,536 fuel · 24,000 E", or why it cannot go. */
    private Component shipFigures(CompoundTag reach) {
        if (reach.contains("problem")) return json(reach.getString("problem"));
        Component energy = reach.getInt("energy") > 0
            ? Component.translatable("propulsion.starhaven.example_energy", String.format("%,d", reach.getInt("energy"))) : Component.empty();
        return Component.translatable("propulsion.starhaven.planner.this_ship", Travel.duration(reach.getInt("ticks")),
            String.format("%,d", reach.getInt("fuel")), energy);
    }

    private List<String> stops() {
        List<String> out = new ArrayList<>();
        for (Tag t : plan().getList("stops", Tag.TAG_STRING)) out.add(t.getAsString());
        return out;
    }

    private void click() {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    /** Adds a stop at the end of the plan (the Odyssey plans the place's orbit: it never lands). */
    public void addStop(Planet p) {
        List<String> list = stops();
        if (list.size() >= com.starhaven.propulsion.RoutePlan.MAX_LEGS) return;
        list.add((planOdyssey && !p.orbit() ? Planets.orbitOf(p) : p).id());
        com.starhaven.client.propulsion.PlanClient.request(planRef, list);
    }

    private void removeLast() {
        List<String> list = stops();
        if (list.isEmpty()) return;
        list.removeLast();
        com.starhaven.client.propulsion.PlanClient.request(planRef, list);
    }

    private void clearPlan() {
        com.starhaven.client.propulsion.PlanClient.request(planRef, List.of());
    }

    /** Back to the Navigation (or the bridge) with this destination selected; the pilot still launches it. */
    public void go(Planet p) {
        if (onGo != null) {
            onGo.accept(p);
            return;
        }
        if (parent instanceof com.starhaven.client.screen.NavigationScreen nav) nav.selectPlace(p.id());
        else if (parent instanceof com.starhaven.client.odyssey.OdysseyScreen bridge) bridge.plot((p.orbit() ? p : Planets.orbitOf(p)).id());
        minecraft.setScreen(parent);
    }

    /** For tests and screenshots: show the plan (true) or the places (false). */
    public void showPlan(boolean plan) {
        planTab = plan;
        planScroll = 0;
    }

    /** A small flat button drawn in the side panel; registers its click area. Returns its width. */
    private int smallButton(GuiGraphics g, int x, int y, Component label, boolean active, int mouseX, int mouseY, Runnable action) {
        int w = font.width(label) + 8;
        if (!UiTheme.lineVisible(y) || !UiTheme.lineVisible(y + 2)) return w;
        boolean hover = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 11;
        g.fill(x, y, x + w, y + 11, !active ? 0xFF1A2A38 : hover ? 0xFF2FC4B6 : 0xFF1E7F78);
        g.fill(x, y + 10, x + w, y + 11, 0xFF0A141E);
        side(g, label, x + 4, y + 2, !active ? 0xFF9AAAB8 : hover ? 0xFF10202F : 0xFFFFFFFF, false);
        if (active) {
            hits.add(new int[]{x, y, x + w, y + 11});
            hitActions.add(action);
        }
        return w;
    }

    /** A tab: the open one is lit (teal, white text, not clickable), the other one a dark button. Returns its width. */
    private int tab(GuiGraphics g, int x, int y, Component label, boolean open, int mouseX, int mouseY, Runnable action) {
        if (!open) return smallButton(g, x, y, label, true, mouseX, mouseY, action) ;
        int w = font.width(label) + 8;
        g.fill(x, y, x + w, y + 11, UiTheme.TEAL);
        side(g, label, x + 4, y + 2, 0xFF10202F, false);
        return w;
    }

    private void fitLine(GuiGraphics g, Component text, int x, int y, int w, int colour) {
        String full = text.getString(), shown = UiTheme.fit(font, full, w);
        side(g, shown, x, y, colour, false);
        if (!shown.equals(full)) clippedTips.add(new Object[]{x, y - 1, x + w, y + 9, full});
    }

    /** The plan's route across the map: solid orange lines between the stars of consecutive stops, numbered. */
    private void drawPlanPath(GuiGraphics g) {
        Planets.Star prev = here();
        java.util.Map<Planets.Star, StringBuilder> numbers = new java.util.LinkedHashMap<>();
        int i = 1;
        for (Tag t : plan().getList("legs", Tag.TAG_COMPOUND)) {
            Planet to = Planets.byId(((CompoundTag) t).getString("to")).orElse(null);
            if (to == null) continue;
            Planets.Star s = Planets.star(to);
            if (!s.equals(prev)) {
                int x1 = sx(prev.x()), y1 = sy(prev.y()), x2 = sx(s.x()), y2 = sy(s.y());
                int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
                for (int k = 0; k <= steps; k++) {
                    int x = x1 + (x2 - x1) * k / Math.max(1, steps), y = y1 + (y2 - y1) * k / Math.max(1, steps);
                    g.fill(x, y, x + 2, y + 2, ((CompoundTag) t).contains("problem") ? UiTheme.NO_GO : UiTheme.ORANGE);
                }
            }
            StringBuilder sb = numbers.computeIfAbsent(s, k -> new StringBuilder());
            if (!sb.isEmpty()) sb.append(',');
            sb.append(i);
            prev = s;
            i++;
        }
        planNumbers = numbers;
    }

    private java.util.Map<Planets.Star, StringBuilder> planNumbers = java.util.Map.of();

    /** The stop numbers beside the plan's stars (after the star names, where they fit). */
    private void drawPlanNumbers(GuiGraphics g) {
        for (var e : planNumbers.entrySet()) {
            String label = e.getValue().toString();
            int x = sx(e.getKey().x()) + 8, y = sy(e.getKey().y()) - 14;
            int w = font.width(label);
            if (!claim(x - 2, y - 2, w + 4, 12)) continue;
            g.fill(x - 2, y - 2, x + w + 2, y + 9, 0xE0301808);
            g.drawString(font, label, x, y, UiTheme.ORANGE, false);
        }
    }

    private Component[] planButtonLabels() {
        return new Component[]{Component.translatable("propulsion.starhaven.planner.go_first"),
            Component.translatable("propulsion.starhaven.planner.remove_last"), Component.translatable("propulsion.starhaven.planner.clear")};
    }

    /** Lines the plan's buttons need at the side panel's width. */
    private int planButtonRows() {
        int x0 = sideX + 3, right = sideX + sideW - 3, bx = x0, rows = 1;
        for (Component c : planButtonLabels()) {
            int w = font.width(c) + 8;
            if (bx > x0 && bx + w > right) {
                bx = x0;
                rows++;
            }
            bx += w + 3;
        }
        return rows;
    }

    private void drawPlanSide(GuiGraphics g, int mouseX, int mouseY) {
        UiTheme.display(g, sideX, mapY - 1, sideW, mapH + 2);
        int x = sideX + 5, w = sideW - 10;
        // tabs: the selected star's places / the plan
        int n = plan().getList("legs", Tag.TAG_COMPOUND).size();
        if (!embedded) {   // embedded: the Navigation's own Galaxy / Plan tabs choose
            int tx = sideX + 3;
            tx += tab(g, tx, mapY + 2, Component.translatable("propulsion.starhaven.planner.tab_places"), !planTab, mouseX, mouseY, () -> showPlan(false)) + 3;
            tab(g, tx, mapY + 2, Component.translatable("propulsion.starhaven.planner.tab_plan", n, com.starhaven.propulsion.RoutePlan.MAX_LEGS),
                planTab, mouseX, mouseY, () -> showPlan(true));
            g.fill(sideX + 3, mapY + 13, sideX + sideW - 3, mapY + 14, UiTheme.TEAL_DIM);
        }
        int buttonRows = planTab ? planButtonRows() : 0;
        int top = mapY + (embedded ? 4 : 17), bottom = mapY + mapH - (planTab ? 2 + 13 * buttonRows : 2);
        if (planTab && planReady()) {
            // the plan's own buttons, at the bottom of the panel (on two lines when one is too narrow for them)
            int x0 = sideX + 3, right = sideX + sideW - 3;
            int bx = x0, by = mapY + mapH - 13 * buttonRows;
            boolean any = n > 0;
            String first = any ? plan().getList("legs", Tag.TAG_COMPOUND).getCompound(0).getString("to") : "";
            Component[] labels = planButtonLabels();
            Runnable[] actions = {() -> Planets.byId(first).ifPresent(this::go), this::removeLast, this::clearPlan};
            for (int i = 0; i < labels.length; i++) {
                int bw = font.width(labels[i]) + 8;
                if (bx > x0 && bx + bw > right) {
                    bx = x0;
                    by += 13;
                }
                bx += smallButton(g, bx, by, labels[i], any, mouseX, mouseY, actions[i]) + 3;
            }
        }
        com.starhaven.client.ui.Ui.scissor(g, sideX + 1, top, sideX + sideW - 1, bottom);
        UiTheme.band(top, bottom);
        int hitsBefore = hits.size();
        int y = top + 2 - planScroll;
        if (!planReady()) {
            y = UiTheme.paragraph(g, font, Component.translatable(com.starhaven.client.propulsion.PlanClient.fresh
                ? "propulsion.starhaven.planner.unavailable" : "galaxy.starhaven.loading"), x, y, w, UiTheme.TEXT_DIM);
        } else if (planTab) {
            y = drawPlanList(g, x, y, w);
        } else {
            y = drawPlaces(g, x, y, w, mouseX, mouseY);
        }
        planHeight = y + planScroll - top;
        UiTheme.noBand();
        g.disableScissor();
        // clicks only count inside the visible part of the list
        for (int i = hits.size() - 1; i >= hitsBefore; i--) {
            int[] h = hits.get(i);
            if (h[1] < top || h[3] > bottom) {
                hits.remove(i);
                hitActions.remove(i);
            }
        }
        int visible = bottom - top;
        if (planHeight > visible) {
            int barH = Math.max(10, visible * visible / planHeight);
            int barY = top + (visible - barH) * planScroll / Math.max(1, planHeight - visible);
            g.fill(sideX + sideW - 3, barY, sideX + sideW - 1, barY + barH, UiTheme.TEAL);
        }
    }

    /** The selected star (or the current one): this ship's crossing, then every known place with + (add) and Go. */
    private int drawPlaces(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        Planets.Star s = selected != null ? selected : here();
        Known k = known(s);
        UiTheme.disc(g, x + 3, y + 4, 3, k == Known.UNKNOWN ? 0xFF5E7080 : 0xFF000000 | s.colour());
        side(g, UiTheme.fit(font, name(s).getString(), w - 10), x + 10, y, UiTheme.CYAN, false);
        y += 11;
        g.fill(x, y, x + w, y + 1, UiTheme.TEAL_DIM);
        y += 4;
        Component who = Component.translatable("propulsion.starhaven.planner.ship_line", plan().getString("name"),
            Component.translatable("ship.starhaven." + plan().getString("class")));
        fitLine(g, who, x, y, w, UiTheme.TEXT_DIM);
        y += 10;
        if (s.equals(here())) {
            y = UiTheme.paragraph(g, font, Component.translatable("galaxy.starhaven.you_are_at", herePlace().displayName()), x, y, w, UiTheme.ORANGE);
        } else if (k == Known.CHARTED) {
            CompoundTag reach = starReach(s);
            if (reach != null) y = UiTheme.paragraph(g, font, shipFigures(reach), x, y, w, reach.contains("problem") ? UiTheme.ORANGE : UiTheme.GO);
        }
        if (k != Known.CHARTED) return UiTheme.paragraph(g, font, statusOf(s), x, y + 2, w, UiTheme.TEXT_DIM);
        y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.places_help"), x, y + 3, w, UiTheme.TEXT_DIM) + 2;
        boolean full = stops().size() >= com.starhaven.propulsion.RoutePlan.MAX_LEGS;
        Planet at = herePlace();
        for (Planet p : Planets.aroundStar(s)) {
            CompoundTag reach = placeReach(p);
            boolean here = p.equals(at);
            // right side: [+] [Go]
            Component goLabel = Component.translatable("propulsion.starhaven.planner.go");
            int goW = font.width(goLabel) + 8, plusW = font.width("+") + 8;
            int bx = x + w - goW - 3 - plusW;
            smallButton(g, bx, y - 1, Component.literal("+"), !here && !full, mouseX, mouseY, () -> addStop(p));
            smallButton(g, bx + plusW + 3, y - 1, goLabel, !here, mouseX, mouseY, () -> go(p));
            fitLine(g, Component.literal((here ? "▶ " : "• ") + p.displayName().getString()), x, y, bx - x - 3,
                here ? UiTheme.ORANGE : Galaxy.visited(minecraft.player, p) ? UiTheme.TEXT : UiTheme.TEXT_DIM);
            y += 11;
            if (reach != null && !here) {
                Component line = reach.contains("problem") ? json(reach.getString("problem")) : shipFigures(reach);
                fitLine(g, Component.literal("  ").append(line), x, y, w, reach.contains("problem") ? UiTheme.ORANGE : UiTheme.TEXT_DIM);
                y += 10;
            }
            y += 2;
        }
        return y;
    }

    /** The plan, leg by leg: time, fuel, charge, fuel left, refuelling at the stop, dangers, problems; the way back. */
    private int drawPlanList(GuiGraphics g, int x, int y, int w) {
        CompoundTag info = plan();
        y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.ship_line", info.getString("name"),
            Component.translatable("ship.starhaven." + info.getString("class"))), x, y, w, UiTheme.CYAN);
        int energy = info.getInt("energy");
        y = UiTheme.paragraph(g, font, energy >= 0 && info.getInt("energyCapacity") > 0
            ? Component.translatable("propulsion.starhaven.planner.reserves", String.format("%,d", info.getInt("fuel")), String.format("%,d", info.getInt("capacity")),
                String.format("%,d", energy), String.format("%,d", info.getInt("energyCapacity")))
            : Component.translatable("propulsion.starhaven.planner.fuel_only", String.format("%,d", info.getInt("fuel")), String.format("%,d", info.getInt("capacity"))),
            x, y, w, UiTheme.TEXT_DIM);
        y = UiTheme.paragraph(g, font, info.getString("engines").isEmpty() ? Component.translatable("propulsion.starhaven.fitted_none")
            : Component.translatable("propulsion.starhaven.planner.engines", info.getString("engines")), x, y, w, UiTheme.TEXT_DIM) + 3;
        ListTag legs = info.getList("legs", Tag.TAG_COMPOUND);
        if (legs.isEmpty()) {
            return UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.empty", com.starhaven.propulsion.RoutePlan.MAX_LEGS),
                x, y, w, UiTheme.TEXT_DIM);
        }
        int i = 1;
        for (Tag t : legs) {
            CompoundTag l = (CompoundTag) t;
            y = legLines(g, l, Component.translatable("propulsion.starhaven.planner.leg_head", i, place(l.getString("from")), place(l.getString("to"))), x, y, w) + 3;
            i++;
        }
        if (info.contains("back")) {
            CompoundTag b = info.getCompound("back");
            y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.back", place(b.getString("to")), Travel.duration(b.getInt("ticks")),
                String.format("%,d", b.getInt("fuel"))), x, y, w, b.contains("problem") ? UiTheme.ORANGE : UiTheme.TEXT);
            if (b.contains("problem")) y = UiTheme.paragraph(g, font, json(b.getString("problem")), x + 6, y, w - 6, UiTheme.ORANGE);
            y += 3;
        }
        int te = info.getInt("totalEnergy");
        y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.total", Travel.duration(info.getInt("totalTicks")),
            String.format("%,d", info.getInt("totalFuel")), te > 0 ? Component.translatable("propulsion.starhaven.example_energy", String.format("%,d", te)) : Component.empty()),
            x, y, w, UiTheme.CYAN);
        return UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.plan.advisory"), x, y + 2, w, UiTheme.TEXT_DIM);
    }

    private Component place(String id) {
        return Planets.byId(id).map(Planet::displayName).orElse(Component.literal(id));
    }

    private int legLines(GuiGraphics g, CompoundTag l, Component head, int x, int y, int w) {
        y = UiTheme.paragraph(g, font, head, x, y, w, l.contains("problem") ? UiTheme.NO_GO : UiTheme.CYAN);
        int e = l.getInt("energy");
        y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.leg_figures", Travel.duration(l.getInt("ticks")),
            String.format("%,d", l.getInt("fuel")), e > 0 ? Component.translatable("propulsion.starhaven.example_energy", String.format("%,d", e)) : Component.empty(),
            json(l.getString("engine"))), x + 6, y, w - 6, UiTheme.TEXT);
        y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.planner.fuel_left", String.format("%,d", l.getInt("fuelAfter"))),
            x + 6, y, w - 6, UiTheme.TEXT_DIM);
        if (l.contains("warning")) y = UiTheme.paragraph(g, font, json(l.getString("warning")), x + 6, y, w - 6, UiTheme.ORANGE);
        if (l.contains("problem")) y = UiTheme.paragraph(g, font, json(l.getString("problem")), x + 6, y, w - 6, UiTheme.NO_GO);
        ListTag refuel = l.getList("refuel", Tag.TAG_STRING), dangers = l.getList("dangers", Tag.TAG_STRING);
        y = UiTheme.paragraph(g, font, refuel.isEmpty() ? Component.translatable("propulsion.starhaven.planner.no_refuel")
            : Component.translatable("propulsion.starhaven.plan.refuel", joined(refuel)), x + 6, y, w - 6, refuel.isEmpty() ? UiTheme.TEXT_DIM : UiTheme.CYAN);
        if (!dangers.isEmpty()) {
            y = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.plan.dangers", joined(dangers)), x + 6, y, w - 6, 0xFFE0B070);
        }
        return y;
    }

    private Component joined(ListTag list) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(json(list.getString(i)));
        }
        return out;
    }
}

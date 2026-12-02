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
    private static final int DIM_TEXT = 0xFF6C7A88;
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
    }

    // ------------------------------------------------------------------ layout and view

    @Override
    protected void init() {
        frameX = 4;
        frameY = 4;
        frameW = width - 8;
        frameH = height - 8;
        sideW = Mth.clamp(width / 3, 112, 172);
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
        long time = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        drawMap(g, mouseX, mouseY, time + partialTick);
        drawSide(g);
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY, float time) {
        UiTheme.display(g, mapX - 1, mapY - 1, mapW + 2, mapH + 2);
        g.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);
        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xFF04070D);
        g.flush();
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
            String label = Component.translatable("galaxy.starhaven.ring", r).getString();
            if (hy - pr - 10 > mapY + 14) g.drawString(font, label, hx - font.width(label) / 2, hy - pr - 10, 0xFF3A5670, false);
        }
        // route lines from here to every charted star, with the standard crossing and base fuel
        for (Planets.Star s : Planets.STARS) {
            if (s.equals(here) || known(s) != Known.CHARTED) continue;
            int x2 = sx(s.x()), y2 = sy(s.y());
            dashedLine(g, hx, hy, x2, y2, 0xFF3FB6C0, (int) (time / 2));
            Component label = Component.translatable("galaxy.starhaven.route_label", Travel.duration(Galaxy.crossingTicks(here, s)),
                String.format("%,d", Galaxy.crossingFuel(here, s)));
            int lw = font.width(label);
            double len = Math.hypot(x2 - hx, y2 - hy);
            if (len > lw + 14) {
                int mx = (hx + x2) / 2 - lw / 2, my = (hy + y2) / 2 - 4;
                g.fill(mx - 2, my - 2, mx + lw + 2, my + 10, 0xC0081420);
                g.drawString(font, label, mx, my, 0xFF8FDCE4, false);
            }
        }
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
            String label = k == Known.UNKNOWN ? "?" : s.displayName().getString();
            int lw = font.width(label);
            int lx = Mth.clamp(x - lw / 2, mapX + 2, mapX + mapW - 2 - lw);
            // the current star's name is orange (with the pulsing ring and the legend's "you"); no extra label to collide
            int labelColour = s.equals(here) ? UiTheme.ORANGE : k == Known.CHARTED ? UiTheme.TEXT : k == Known.RESOLVABLE ? UiTheme.TEXT_DIM : DIM_TEXT;
            g.drawString(font, label, lx, y + 9, labelColour, true);
        }
        // help line, legend and scale bar
        g.drawString(font, UiTheme.fit(font, Component.translatable("galaxy.starhaven.help").getString(), mapW - 8), mapX + 4, mapY + 4,
            0xFF5C7488, false);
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
        g.enableScissor(sideX + 1, mapY, sideX + sideW - 1, mapY + mapH);
        int y = top - sideScroll;
        UiTheme.disc(g, x + 3, y + 4, 3, k == Known.UNKNOWN ? 0xFF5E7080 : 0xFF000000 | s.colour());
        g.drawString(font, UiTheme.fit(font, name(s).getString(), w - 10), x + 10, y, UiTheme.CYAN, false);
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
                g.drawString(font, UiTheme.fit(font, line, w - 12), x, y, p.equals(at) ? UiTheme.ORANGE : been ? UiTheme.TEXT : UiTheme.TEXT_DIM, false);
                if (been) g.drawString(font, "✓", x + w - 7, y, UiTheme.CYAN, false);
                y += 10;
            }
            y = header(g, "galaxy.starhaven.stations", x, y + 4, w);
            y = serverList(g, "stations", s, x, y, w, true);
            y = header(g, "galaxy.starhaven.docks", x, y + 4, w);
            y = serverList(g, "docks", s, x, y, w, false);
        }
        sideHeight = y + sideScroll - top;
        g.disableScissor();
        int visible = mapH - 6;
        if (sideHeight > visible) {
            int barH = Math.max(10, visible * visible / sideHeight);
            int barY = mapY + 2 + (visible - barH) * sideScroll / Math.max(1, sideHeight - visible);
            g.fill(sideX + sideW - 3, barY, sideX + sideW - 1, barY + barH, UiTheme.TEAL);
        }
    }

    private int header(GuiGraphics g, String key, int x, int y, int w) {
        g.drawString(font, UiTheme.fit(font, Component.translatable(key).getString(), w), x, y, UiTheme.TEAL, false);
        return y + 11;
    }

    /** Stations ({orbit}) or pads ({planet}) around a star, from the server's answer. */
    private int serverList(GuiGraphics g, String list, Planets.Star s, int x, int y, int w, boolean stations) {
        if (!GalaxyClient.fresh) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("galaxy.starhaven.loading").getString(), w), x, y, UiTheme.TEXT_DIM, false);
            return y + 10;
        }
        int n = 0;
        for (Tag t : GalaxyClient.info.getList(list, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Planet p = Planets.byId(c.getString(stations ? "orbit" : "planet")).orElse(null);
            if (p == null || !Planets.star(p).equals(s)) continue;
            String name = stations ? c.getString("name") : (c.getString("station").isEmpty() ? c.getString("name")
                : c.getString("station") + " — " + c.getString("name"));
            g.drawString(font, UiTheme.fit(font, "• " + name, w), x, y, UiTheme.TEXT, false);
            y += 10;
            g.drawString(font, UiTheme.fit(font, "  " + p.displayName().getString(), w), x, y, UiTheme.TEXT_DIM, false);
            y += 10;
            n++;
        }
        if (n == 0) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("galaxy.starhaven.none").getString(), w), x, y, UiTheme.TEXT_DIM, false);
            y += 10;
        }
        return y;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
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
    }
}

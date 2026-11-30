package com.starboundfrontier.client;

import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.navigation.NavigationData.Entry;
import com.starboundfrontier.network.SBNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Navigation computer. Schematic system map, every destination with its fuel cost and status, and a detail readout:
 * distance, travel time, environment, delta-v legs, fuel after arrival, return feasibility, verified fuel there, and a
 * plain-language list of anything that prevents the journey. All numbers come from the server.
 */
public class NavigationScreen extends Screen {

    private static final int W = 404;
    private static final int H = 244;
    private static final int ROW = 12;
    private static final int LIST_W = 158;
    private static final String SOL = "ad_astra:solar_system";

    private NavigationData data;
    private final Map<String, Component> decoded = new HashMap<>();
    private int selected;
    private int scroll;
    private int detailScroll;
    private int left;
    private int top;
    private Button setCourse;
    private Button clearCourse;
    private Button launch;

    public NavigationScreen(NavigationData data) {
        super(Component.translatable("screen.starbound_frontier.navigation"));
        this.data = data;
        this.selected = indexOf(data.selectedKey());
        if (selected < 0) selected = firstReachable();
    }

    public String shipKey() {
        return data.shipKey();
    }

    public void update(NavigationData fresh) {
        String keep = current() != null ? current().key() : fresh.selectedKey();
        this.data = fresh;
        decoded.clear();
        int idx = indexOf(keep);
        this.selected = idx >= 0 ? idx : Math.min(selected, fresh.entries().size() - 1);
        refreshButtons();
    }

    private int indexOf(String key) {
        for (int i = 0; i < data.entries().size(); i++) if (data.entries().get(i).key().equals(key)) return i;
        return -1;
    }

    private int firstReachable() {
        for (int i = 0; i < data.entries().size(); i++) {
            Entry e = data.entries().get(i);
            if (e.compatible() && e.fuelCost() <= data.fuelMb()) return i;
        }
        return data.entries().isEmpty() ? -1 : 0;
    }

    private Entry current() {
        return selected >= 0 && selected < data.entries().size() ? data.entries().get(selected) : null;
    }

    private Component text(String json) {
        if (json.isEmpty()) return Component.empty();
        return decoded.computeIfAbsent(json, j -> {
            HolderLookup.Provider registries = Minecraft.getInstance().level != null
                ? Minecraft.getInstance().level.registryAccess() : net.minecraft.core.RegistryAccess.EMPTY;
            Component c = Component.Serializer.fromJson(j, registries);
            return c == null ? Component.literal(j) : c;
        });
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int by = top + H - 22;
        int bw = 70;
        int x = left + W - 6 - 4 * (bw + 4) + 4;
        setCourse = addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.set_course"), b -> {
            Entry e = current();
            if (e != null) ClientPlayNetworking.send(new SBNetwork.SetCourse(data.shipKey(), e.key()));
        }).bounds(x, by, bw, 18).build());
        clearCourse = addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.clear_course"),
            b -> ClientPlayNetworking.send(new SBNetwork.SetCourse(data.shipKey(), ""))).bounds(x + bw + 4, by, bw, 18).build());
        launch = addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.launch"),
            b -> ClientPlayNetworking.send(new SBNetwork.Launch(data.shipKey()))).bounds(x + 2 * (bw + 4), by, bw, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x + 3 * (bw + 4), by, bw, 18).build());
        refreshButtons();
    }

    private void refreshButtons() {
        if (setCourse == null) return;
        Entry e = current();
        setCourse.active = e != null && e.compatible() && !e.key().equals(data.selectedKey());
        clearCourse.active = !data.selectedKey().isEmpty();
        Entry planned = indexOf(data.selectedKey()) >= 0 ? data.entries().get(indexOf(data.selectedKey())) : null;
        launch.visible = data.crewed();
        launch.active = data.crewed() && planned != null && planned.compatible() && planned.fuelCost() <= data.fuelMb();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.panel(g, left, top, W, H);
        String ship = data.shipName().isEmpty() ? Component.translatable(data.hullKey()).getString() : data.shipName();
        UiTheme.header(g, font, left + 1, top + 1, W - 2,
            Component.translatable("screen.starbound_frontier.navigation").append(" — " + ship));
        Component origin = Component.translatable("screen.starbound_frontier.departing",
            Component.translatable(data.originLabelKey()),
            Component.translatable(data.originOrbit() ? "screen.starbound_frontier.site.orbit" : "screen.starbound_frontier.site.surface"));
        g.drawString(font, origin, left + W - 6 - font.width(origin), top + 3, UiTheme.TEXT_DIM, false);

        renderMap(g, left + 6, top + 17, W - 12, 44);
        renderList(g, left + 6, top + 65, LIST_W, H - 65 - 40, mouseX, mouseY);
        renderDetails(g, left + LIST_W + 10, top + 65, W - LIST_W - 16, H - 65 - 40);
        renderShipLine(g, left + 6, top + H - 35, W - 12);
    }

    private void renderMap(GuiGraphics g, int x, int y, int w, int h) {
        UiTheme.inset(g, x, y, w, h);
        for (int gx = x + 8; gx < x + w - 1; gx += 16) g.fill(gx, y + 1, gx + 1, y + h - 1, UiTheme.GRID);
        for (int gy = y + 8; gy < y + h - 1; gy += 16) g.fill(x + 1, gy, x + w - 1, gy + 1, UiTheme.GRID);
        int cy = y + h / 2 - 3;
        int solW = (int) (w * 0.72);
        UiTheme.disc(g, x + 2, cy, 9, 0xFFFFC34A);
        UiTheme.disc(g, x + 2, cy, 6, 0xFFFFE28A);
        g.drawString(font, Component.translatable("system.starbound_frontier.sol"), x + 4, y + h - 10, UiTheme.TEXT_MUTED, false);
        int px = x + solW + 10;
        g.fill(x + solW, y + 4, x + solW + 1, y + h - 4, UiTheme.BEZEL_DARK);
        UiTheme.disc(g, px, cy, 6, 0xFFD9573B);
        UiTheme.disc(g, px, cy, 3, 0xFFF08A5D);
        g.drawString(font, Component.translatable("system.starbound_frontier.proxima"), px - 4, y + h - 10, UiTheme.TEXT_MUTED, false);

        Map<String, int[]> drawn = new LinkedHashMap<>();
        for (int i = 0; i < data.entries().size(); i++) {
            Entry e = data.entries().get(i);
            if (drawn.containsKey(e.bodyKey())) continue;
            boolean sol = e.system().equals(SOL);
            int ex = sol ? x + 22 + (int) ((e.orbitRadius() - 0.3) / 1.35 * (solW - 44)) : px + 24 + (int) ((e.orbitRadius() - 0.5) * 30);
            int ey = cy, r = 4;
            if (e.moon()) {
                ex += 9;
                ey -= 9;
                r = 2;
            }
            drawn.put(e.bodyKey(), new int[]{ex, ey, r, i});
        }
        // the origin body may have no entry (e.g. its own surface); draw it from the origin label
        Entry cur = current();
        for (var entry : drawn.entrySet()) {
            int[] p = entry.getValue();
            Entry e = data.entries().get(p[3]);
            int sun = e.system().equals(SOL) ? x + 2 : px;
            if (!e.moon()) UiTheme.ring(g, sun, cy, Math.abs(p[0] - sun), 0x2A8FA3B0);
            UiTheme.disc(g, p[0], p[1], p[2] + 1, UiTheme.shade(e.mapColor(), 0.45));
            UiTheme.disc(g, p[0], p[1], p[2], 0xFF000000 | e.mapColor());
            g.fill(p[0] - p[2] / 2, p[1] - p[2] / 2, p[0] - p[2] / 2 + 1, p[1] - p[2] / 2 + 1, UiTheme.shade(e.mapColor(), 1.5));
            if (cur != null && cur.bodyKey().equals(e.bodyKey())) UiTheme.ring(g, p[0], p[1], p[2] + 4, UiTheme.ACCENT);
            if (e.bodyKey().equals(data.originLabelKey())) {
                g.fill(p[0] - 1, p[1] + p[2] + 3, p[0] + 2, p[1] + p[2] + 4, UiTheme.AMBER);
                g.fill(p[0], p[1] + p[2] + 2, p[0] + 1, p[1] + p[2] + 3, UiTheme.AMBER);
            }
            if (!e.moon()) {
                Component name = Component.translatable(e.bodyKey());
                g.drawString(font, name, p[0] - font.width(name) / 2, cy + 8,
                    cur != null && cur.bodyKey().equals(e.bodyKey()) ? UiTheme.ACCENT : UiTheme.TEXT_DIM, false);
            }
        }
    }

    private void renderList(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        UiTheme.inset(g, x, y, w, h);
        int rows = (h - 2) / ROW;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, data.entries().size() - rows)));
        if (data.entries().isEmpty()) {
            for (FormattedCharSequence line : font.split(Component.translatable("screen.starbound_frontier.no_destinations"), w - 8)) {
                g.drawString(font, line, x + 4, y + 4, UiTheme.TEXT_DIM, false);
                y += 9;
            }
            return;
        }
        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        for (int i = 0; i < rows && i + scroll < data.entries().size(); i++) {
            int idx = i + scroll;
            Entry e = data.entries().get(idx);
            int ry = y + 1 + i * ROW;
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + ROW;
            if (idx == selected) g.fill(x + 1, ry, x + w - 1, ry + ROW, UiTheme.SELECTION);
            else if (hover) g.fill(x + 1, ry, x + w - 1, ry + ROW, 0x22FFFFFF);
            if (e.key().equals(data.selectedKey())) g.fill(x + 1, ry, x + 3, ry + ROW, UiTheme.ACCENT);
            UiTheme.disc(g, x + 8, ry + 6, 3, 0xFF000000 | e.mapColor());
            boolean ok = e.compatible();
            boolean fuelOk = e.fuelCost() <= data.fuelMb();
            String cost = ok ? shortMb(e.fuelCost()) : "⚠";
            int costW = font.width(cost);
            g.drawString(font, font.plainSubstrByWidth(label(e), w - 22 - costW - 4), x + 15, ry + 2, ok ? UiTheme.TEXT : UiTheme.TEXT_MUTED, false);
            g.drawString(font, cost, x + w - 4 - costW, ry + 2, !ok ? UiTheme.NO_GO : fuelOk ? UiTheme.GO : UiTheme.AMBER, false);
        }
        g.disableScissor();
        if (data.entries().size() > rows) {
            int barH = Math.max(8, (h - 2) * rows / data.entries().size());
            int barY = y + 1 + (h - 2 - barH) * scroll / Math.max(1, data.entries().size() - rows);
            g.fill(x + w - 3, barY, x + w - 1, barY + barH, UiTheme.ACCENT_DIM);
        }
    }

    private String label(Entry e) {
        String body = Component.translatable(e.bodyKey()).getString();
        return switch (e.type()) {
            case "ORBIT" -> Component.translatable("destination.starbound_frontier.orbit", body).getString();
            case "STATION", "DOCK" -> body + " ◆ " + (e.label().isEmpty() ? Component.translatable("screen.starbound_frontier.station").getString() : e.label());
            default -> body;
        };
    }

    private void renderDetails(GuiGraphics g, int x, int y, int w, int h) {
        UiTheme.inset(g, x, y, w, h);
        Entry e = current();
        if (e == null) return;
        int tx = x + 5;
        int limit = y + h - 3;
        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        int ty = y + 4 - detailScroll;

        g.drawString(font, font.plainSubstrByWidth(label(e), w - 60), tx, ty, UiTheme.ACCENT, false);
        String site = Component.translatable("screen.starbound_frontier.site." + e.type().toLowerCase()).getString();
        g.drawString(font, site, x + w - 5 - font.width(site), ty, UiTheme.TEXT_DIM, false);
        ty += 11;
        String travel = Component.translatable("screen.starbound_frontier.distance_time", e.distance(), e.durationTicks() / 20).getString();
        g.drawString(font, travel, tx, ty, UiTheme.TEXT_DIM, false);
        ty += 10;
        String env = String.format("g %.2f m/s²  ·  %d °C  ·  ", e.gravity(), e.temperature())
            + Component.translatable(e.oxygen() ? "screen.starbound_frontier.air" : "screen.starbound_frontier.no_air").getString();
        ty = paragraph(g, Component.literal(env), tx, ty, w - 10, e.oxygen() ? UiTheme.TEXT : UiTheme.AMBER) + 1;

        double total = e.ascent() + e.transfer() + e.descent() + e.docking();
        List<String> legs = new ArrayList<>();
        if (e.ascent() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.ascent", fmt(e.ascent())).getString());
        if (e.transfer() > 0) legs.add(Component.translatable(e.interstellar() ? "screen.starbound_frontier.leg.interstellar" : "screen.starbound_frontier.leg.transfer", fmt(e.transfer())).getString());
        if (e.descent() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.descent", fmt(e.descent())).getString());
        if (e.docking() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.docking", fmt(e.docking())).getString());
        ty = paragraph(g, Component.literal("Δv " + fmt(total) + " km/s  " + String.join(" · ", legs)), tx, ty, w - 10, UiTheme.TEXT_DIM) + 2;

        long cap = Math.max(1, data.capacityMb());
        long after = data.fuelMb() - e.fuelCost();
        boolean fuelOk = after >= 0;
        double fill = Math.max(0, after) / (double) cap;
        UiTheme.gauge(g, tx, ty, w - 10, 8, fuelOk ? fill : data.fuelMb() / (double) cap,
            fuelOk ? fill : 0, data.fuelMb() / (double) cap, UiTheme.ACCENT_DIM, fuelOk ? UiTheme.AMBER : UiTheme.NO_GO);
        ty += 11;
        g.drawString(font, Component.translatable("screen.starbound_frontier.journey_cost", mb(e.fuelCost()), mb(data.fuelMb()), mb(cap)), tx, ty, UiTheme.AMBER, false);
        ty += 10;
        Component fuelLine = fuelOk ? Component.translatable("screen.starbound_frontier.remaining", mb(after))
            : e.fuelCost() > cap ? Component.translatable("screen.starbound_frontier.beyond_range", mb(e.fuelCost() - cap))
            : Component.translatable("screen.starbound_frontier.short_by", mb(-after));
        g.drawString(font, fuelLine, tx, ty, fuelOk ? UiTheme.GO : UiTheme.NO_GO, false);
        ty += 10;
        long available = Math.max(0, after) + e.knownFuel();
        boolean returnOk = available >= e.returnCost();
        g.drawString(font, Component.translatable(returnOk ? "screen.starbound_frontier.return_ok" : "screen.starbound_frontier.return_no", mb(e.returnCost())),
            tx, ty, returnOk ? UiTheme.GO : UiTheme.AMBER, false);
        ty += 10;
        Component depots = e.knownDepots() > 0 ? Component.translatable("screen.starbound_frontier.depots", e.knownDepots(), mb(e.knownFuel()))
            : Component.translatable("screen.starbound_frontier.no_depots");
        g.drawString(font, depots, tx, ty, e.knownDepots() > 0 ? UiTheme.TEXT : UiTheme.TEXT_MUTED, false);
        ty += 12;

        for (String json : e.blockers()) ty = paragraph(g, Component.literal("✖ ").append(text(json)), tx, ty, w - 10, UiTheme.NO_GO);
        if (!e.route().isEmpty()) ty = paragraph(g, Component.literal("↳ ").append(text(e.route())), tx, ty, w - 10, UiTheme.ACCENT);
        for (String json : e.warnings()) ty = paragraph(g, Component.literal("▲ ").append(text(json)), tx, ty, w - 10, UiTheme.AMBER);
        for (String json : data.shipWarnings()) ty = paragraph(g, Component.literal("▲ ").append(text(json)), tx, ty, w - 10, UiTheme.AMBER);
        ty += 2;
        for (String role : e.roles()) ty = paragraph(g, Component.literal("▸ ").append(Component.translatable(role)), tx, ty, w - 10, UiTheme.TEXT_DIM);
        g.disableScissor();
        maxDetailScroll = Math.max(0, ty + detailScroll - limit);
    }

    private int maxDetailScroll;

    private int paragraph(GuiGraphics g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            g.drawString(font, line, x, y, color, false);
            y += 9;
        }
        return y + 1;
    }

    private void renderShipLine(GuiGraphics g, int x, int y, int width) {
        UiTheme.inset(g, x, y - 3, width, 13);
        x += 4;
        width -= 8;
        String fuelName = data.fuelFluid().isEmpty() ? Component.translatable("screen.starbound_frontier.empty").getString()
            : String.format("%s x%.2f", Component.translatable("block." + data.fuelFluid().replace(':', '.')).getString(), data.fuelDensity());
        String first = fuelName + " · " + String.format("%,d/%,d mB", data.fuelMb(), data.capacityMb());
        g.drawString(font, first, x, y, UiTheme.TEXT_DIM, false);
        String second = data.crewed()
            ? String.format("%.1f t · %,d/%,d E", data.dryMass() + data.cargoMass(), data.energy(), data.energyCapacity())
            : String.format("%.1f t · %s", data.dryMass() + data.cargoMass(), Component.translatable(data.engineName()).getString());
        g.drawString(font, font.plainSubstrByWidth("  ·  " + second, width - font.width(first)), x + font.width(first), y, UiTheme.TEXT_MUTED, false);
    }

    private static String fmt(double v) {
        return String.format("%.1f", v);
    }

    private static String mb(long v) {
        return String.format("%,d mB", v);
    }

    private static String shortMb(long v) {
        return v >= 10_000 ? String.format("%.1fk", v / 1000.0) : String.format("%,d", v);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = left + 6, ly = top + 65, lh = H - 65 - 28;
        if (mouseX >= lx && mouseX < lx + LIST_W && mouseY >= ly + 1 && mouseY < ly + lh - 1) {
            int idx = scroll + (int) ((mouseY - ly - 1) / ROW);
            if (idx < data.entries().size()) {
                selected = idx;
                detailScroll = 0;
                refreshButtons();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX > left + LIST_W + 10) {
            detailScroll = (int) Math.max(0, Math.min(maxDetailScroll, detailScroll - scrollY * 9));
        } else {
            scroll -= (int) Math.signum(scrollY);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 && selected < data.entries().size() - 1) {
            selected++;
            detailScroll = 0;
            refreshButtons();
            return true;
        }
        if (keyCode == 265 && selected > 0) {
            selected--;
            detailScroll = 0;
            refreshButtons();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}

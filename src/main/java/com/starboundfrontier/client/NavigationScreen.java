package com.starboundfrontier.client;

import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.navigation.NavigationData.Entry;
import com.starboundfrontier.network.SBNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Navigation computer. Shows a schematic map of the known systems, every reachable destination with its fuel cost, and
 * a detail readout (environment, delta-v legs, fuel after arrival, return feasibility, known depots, the body's
 * industrial roles). All numbers come from the server.
 */
public class NavigationScreen extends Screen {

    private static final int W = 392;
    private static final int H = 238;
    private static final int ROW = 12;
    private static final String SOL = "ad_astra:solar_system";

    private NavigationData data;
    private int selected;
    private int scroll;
    private int left;
    private int top;
    private Button setCourse;
    private Button clearCourse;

    public NavigationScreen(NavigationData data) {
        super(Component.translatable("screen.starbound_frontier.navigation"));
        this.data = data;
        this.selected = indexOf(data.selectedKey());
        if (selected < 0) selected = firstReachable();
    }

    public int rocketId() {
        return data.rocketId();
    }

    /** Called when the server sends fresh data (e.g. after setting a course). */
    public void update(NavigationData fresh) {
        String keep = selected >= 0 && selected < data.entries().size() ? data.entries().get(selected).key() : fresh.selectedKey();
        this.data = fresh;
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
            if (e.tierOk(data.tier()) && e.fuelCost() <= data.fuelMb()) return i;
        }
        return data.entries().isEmpty() ? -1 : 0;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int by = top + H - 22;
        setCourse = addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.set_course"), b -> {
            Entry e = current();
            if (e != null) ClientPlayNetworking.send(new SBNetwork.SetCourse(data.rocketId(), e.key()));
        }).bounds(left + W - 6 - 3 * 76 - 8, by, 76, 18).build());
        clearCourse = addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.clear_course"),
            b -> ClientPlayNetworking.send(new SBNetwork.SetCourse(data.rocketId(), ""))).bounds(left + W - 6 - 2 * 76 - 4, by, 76, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(left + W - 6 - 76, by, 76, 18).build());
        refreshButtons();
    }

    private void refreshButtons() {
        if (setCourse == null) return;
        Entry e = current();
        setCourse.active = e != null && e.tierOk(data.tier()) && !e.key().equals(data.selectedKey());
        clearCourse.active = !data.selectedKey().isEmpty();
    }

    private Entry current() {
        return selected >= 0 && selected < data.entries().size() ? data.entries().get(selected) : null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Screen.render draws the (blurred) background first, then widgets; our panels are drawn in renderBackground
        // so they sit above the blur and below the buttons.
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.panel(g, left, top, W, H);
        String ship = data.shipName().isEmpty()
            ? Component.translatable("screen.starbound_frontier.tier_rocket", data.tier()).getString()
            : data.shipName();
        UiTheme.header(g, font, left + 1, top + 1, W - 2,
            Component.translatable("screen.starbound_frontier.navigation").append(" — " + ship));
        Component origin = Component.translatable("screen.starbound_frontier.departing",
            Component.translatable(data.originLabelKey()),
            Component.translatable(data.originOrbit() ? "screen.starbound_frontier.site.orbit" : "screen.starbound_frontier.site.surface"));
        g.drawString(font, origin, left + W - 6 - font.width(origin), top + 3, UiTheme.TEXT_DIM, false);

        renderMap(g, left + 6, top + 17, W - 12, 46, mouseX, mouseY);
        renderList(g, left + 6, top + 67, 150, H - 67 - 28, mouseX, mouseY);
        renderDetails(g, left + 160, top + 67, W - 166, H - 67 - 28);
        renderShipLine(g, left + 6, top + H - 22);
    }

    private void renderMap(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        UiTheme.inset(g, x, y, w, h);
        for (int gx = x + 8; gx < x + w - 1; gx += 16) g.fill(gx, y + 1, gx + 1, y + h - 1, UiTheme.GRID);
        for (int gy = y + 8; gy < y + h - 1; gy += 16) g.fill(x + 1, gy, x + w - 1, gy + 1, UiTheme.GRID);
        int cy = y + h / 2 - 2;
        int solW = (int) (w * 0.72);

        // Sol
        UiTheme.disc(g, x + 2, cy, 9, 0xFFFFC34A);
        UiTheme.disc(g, x + 2, cy, 6, 0xFFFFE28A);
        g.drawString(font, Component.translatable("system.starbound_frontier.sol"), x + 4, y + h - 10, UiTheme.TEXT_MUTED, false);
        // Proxima Centauri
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
            int ey = cy;
            int r = 4;
            if (e.moon()) {
                ex += 9;
                ey -= 9;
                r = 2;
            }
            drawn.put(e.bodyKey(), new int[]{ex, ey, r, i});
        }
        Entry cur = current();
        for (var entry : drawn.entrySet()) {
            int[] p = entry.getValue();
            Entry e = data.entries().get(p[3]);
            if (!e.moon()) UiTheme.ring(g, sunX(e, x, solW, px), cy, Math.abs(p[0] - sunX(e, x, solW, px)), 0x2A8FA3B0);
            boolean origin = e.bodyKey().equals(data.originLabelKey());
            int color = 0xFF000000 | e.mapColor();
            UiTheme.disc(g, p[0], p[1], p[2] + 1, UiTheme.shade(e.mapColor(), 0.45));
            UiTheme.disc(g, p[0], p[1], p[2], color);
            g.fill(p[0] - p[2] / 2, p[1] - p[2] / 2, p[0] - p[2] / 2 + 1, p[1] - p[2] / 2 + 1, UiTheme.shade(e.mapColor(), 1.5));
            if (cur != null && cur.bodyKey().equals(e.bodyKey())) UiTheme.ring(g, p[0], p[1], p[2] + 4, UiTheme.ACCENT);
            if (origin) {
                g.fill(p[0] - 1, p[1] + p[2] + 3, p[0] + 2, p[1] + p[2] + 4, UiTheme.AMBER);
                g.fill(p[0], p[1] + p[2] + 2, p[0] + 1, p[1] + p[2] + 3, UiTheme.AMBER);
            }
            if (!e.moon()) {
                Component name = Component.translatable(e.bodyKey());
                g.drawString(font, name, p[0] - font.width(name) / 2, cy + 8, cur != null && cur.bodyKey().equals(e.bodyKey()) ? UiTheme.ACCENT : UiTheme.TEXT_DIM, false);
            }
        }
    }

    private static int sunX(Entry e, int x, int solW, int px) {
        return e.system().equals(SOL) ? x + 2 : px;
    }

    private void renderList(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        UiTheme.inset(g, x, y, w, h);
        int rows = (h - 2) / ROW;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, data.entries().size() - rows)));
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
            boolean tierOk = e.tierOk(data.tier());
            boolean fuelOk = e.fuelCost() <= data.fuelMb();
            int nameColor = tierOk ? UiTheme.TEXT : UiTheme.TEXT_MUTED;
            String label = label(e);
            String cost = tierOk ? shortMb(e.fuelCost()) : "T" + e.tierRequired();
            int costW = font.width(cost);
            g.drawString(font, font.plainSubstrByWidth(label, w - 22 - costW - 4), x + 15, ry + 2, nameColor, false);
            g.drawString(font, cost, x + w - 4 - costW, ry + 2, !tierOk ? UiTheme.TEXT_MUTED : fuelOk ? UiTheme.GO : UiTheme.NO_GO, false);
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
            case "STATION" -> body + " ◆ " + (e.stationName().isEmpty() ? Component.translatable("screen.starbound_frontier.station").getString() : e.stationName());
            default -> body;
        };
    }

    private void renderDetails(GuiGraphics g, int x, int y, int w, int h) {
        UiTheme.inset(g, x, y, w, h);
        Entry e = current();
        int tx = x + 5;
        int ty = y + 4;
        if (e == null) {
            g.drawString(font, Component.translatable("screen.starbound_frontier.no_destinations"), tx, ty, UiTheme.TEXT_DIM, false);
            return;
        }
        g.drawString(font, label(e), tx, ty, UiTheme.ACCENT, false);
        String site = Component.translatable("screen.starbound_frontier.site." + e.type().toLowerCase()).getString();
        g.drawString(font, site, x + w - 5 - font.width(site), ty, UiTheme.TEXT_DIM, false);
        ty += 12;

        boolean tierOk = e.tierOk(data.tier());
        if (!tierOk) {
            Component why = e.disabled() ? Component.translatable("screen.starbound_frontier.disabled")
                : Component.translatable("screen.starbound_frontier.requires_tier", e.tierRequired(), data.tier());
            g.drawString(font, why, tx, ty, UiTheme.NO_GO, false);
            ty += 11;
        }
        String env = String.format("g %.2f m/s²  ·  %d °C  ·  ", e.gravity(), e.temperature())
            + Component.translatable(e.oxygen() ? "screen.starbound_frontier.air" : "screen.starbound_frontier.no_air").getString();
        g.drawString(font, env, tx, ty, e.oxygen() ? UiTheme.TEXT : UiTheme.AMBER, false);
        ty += 11;

        double total = e.ascent() + e.transfer() + e.descent() + e.docking();
        List<String> legs = new ArrayList<>();
        if (e.ascent() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.ascent", fmt(e.ascent())).getString());
        if (e.transfer() > 0) legs.add(Component.translatable(e.interstellar() ? "screen.starbound_frontier.leg.interstellar" : "screen.starbound_frontier.leg.transfer", fmt(e.transfer())).getString());
        if (e.descent() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.descent", fmt(e.descent())).getString());
        if (e.docking() > 0) legs.add(Component.translatable("screen.starbound_frontier.leg.docking", fmt(e.docking())).getString());
        g.drawString(font, "Δv " + fmt(total) + " km/s", tx, ty, UiTheme.TEXT, false);
        ty += 10;
        for (FormattedCharSequence line : font.split(Component.literal(String.join("  ·  ", legs)), w - 10)) {
            g.drawString(font, line, tx, ty, UiTheme.TEXT_DIM, false);
            ty += 9;
        }
        ty += 3;

        // Fuel gauge: full bar = capacity, bright = fuel after the burn, amber = fuel the journey burns.
        long cap = Math.max(1, data.capacityMb());
        long after = data.fuelMb() - e.fuelCost();
        boolean fuelOk = after >= 0;
        double fill = Math.max(0, after) / (double) cap;
        UiTheme.gauge(g, tx, ty, w - 10, 9, fuelOk ? fill : data.fuelMb() / (double) cap,
            fuelOk ? fill : 0, data.fuelMb() / (double) cap, UiTheme.ACCENT_DIM, fuelOk ? UiTheme.AMBER : UiTheme.NO_GO);
        ty += 12;
        g.drawString(font, Component.translatable("screen.starbound_frontier.journey_cost", mb(e.fuelCost())), tx, ty, UiTheme.AMBER, false);
        ty += 10;
        if (fuelOk) {
            g.drawString(font, Component.translatable("screen.starbound_frontier.remaining", mb(after)), tx, ty, UiTheme.GO, false);
        } else if (e.fuelCost() > cap) {
            g.drawString(font, Component.translatable("screen.starbound_frontier.beyond_range", mb(e.fuelCost() - cap)), tx, ty, UiTheme.NO_GO, false);
        } else {
            g.drawString(font, Component.translatable("screen.starbound_frontier.short_by", mb(-after)), tx, ty, UiTheme.NO_GO, false);
        }
        ty += 10;

        long available = Math.max(0, after) + e.knownFuel();
        boolean returnOk = available >= e.returnCost();
        Component ret = Component.translatable(returnOk ? "screen.starbound_frontier.return_ok" : "screen.starbound_frontier.return_no", mb(e.returnCost()));
        g.drawString(font, ret, tx, ty, returnOk ? UiTheme.GO : UiTheme.AMBER, false);
        ty += 10;
        Component depots = e.knownDepots() > 0
            ? Component.translatable("screen.starbound_frontier.depots", e.knownDepots(), mb(e.knownFuel()))
            : Component.translatable("screen.starbound_frontier.no_depots");
        g.drawString(font, depots, tx, ty, e.knownDepots() > 0 ? UiTheme.TEXT : UiTheme.TEXT_MUTED, false);
        ty += 12;

        int limit = y + h - 4;
        for (String role : e.roles()) {
            for (FormattedCharSequence line : font.split(Component.literal("▸ ").append(Component.translatable(role)), w - 10)) {
                if (ty + 9 > limit) return;
                g.drawString(font, line, tx, ty, UiTheme.TEXT_DIM, false);
                ty += 9;
            }
        }
    }

    /** Two-line ship readout bottom-left: fuel grade, then tank and mass. */
    private void renderShipLine(GuiGraphics g, int x, int y) {
        String fuelName = data.fuelFluid().isEmpty() ? Component.translatable("screen.starbound_frontier.empty").getString()
            : String.format("%s x%.2f", Component.translatable("block." + data.fuelFluid().replace(':', '.')).getString(), data.fuelDensity());
        int width = W - 3 * 80 - 10;
        g.drawString(font, font.plainSubstrByWidth(fuelName, width), x, y, UiTheme.TEXT_DIM, false);
        String tank = String.format("%,d/%,d mB · %.1f t", data.fuelMb(), data.capacityMb(), data.dryMass() + data.cargoMass());
        g.drawString(font, font.plainSubstrByWidth(tank, width), x, y + 10, UiTheme.TEXT_MUTED, false);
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
        int lx = left + 6, ly = top + 67, lw = 150, lh = H - 67 - 28;
        if (mouseX >= lx && mouseX < lx + lw && mouseY >= ly + 1 && mouseY < ly + lh - 1) {
            int idx = scroll + (int) ((mouseY - ly - 1) / ROW);
            if (idx < data.entries().size()) {
                selected = idx;
                refreshButtons();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 && selected < data.entries().size() - 1) { // down
            selected++;
            refreshButtons();
            return true;
        }
        if (keyCode == 265 && selected > 0) { // up
            selected--;
            refreshButtons();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}

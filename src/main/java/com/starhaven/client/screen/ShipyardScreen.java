package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import com.starhaven.space.Upgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shipyard Console. "Build" lists the spacecraft you can construct here (what each is for, every part as have/need,
 * the research and infrastructure it needs); "Docked ship" shows the ship at this dock: its upgrade slots (click an
 * installed module to take it out), the modules you carry (Install), and a full overhaul.
 */
public class ShipyardScreen extends PanelScreen {

    private static final int W = 400, H = 236;
    /** First upgrade-slot row of the "Docked ship" tab (below the name, fuel and "Upgrade slots" lines). */
    private static final int SLOT_Y = 84;
    private static boolean shipTab;
    private int selected;
    private EditBox name;
    /** First visible row of the "modules you carry" list (it scrolls with the mouse wheel when it is too long). */
    private int moduleScroll;
    private static final int MOD_Y = 74, MOD_ROW = 18;

    public ShipyardScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.shipyard_console"), Panels.SHIPYARD, data, W, H);
        if (data.contains("ship")) shipTab = shipTab || data.getList("blueprints", Tag.TAG_COMPOUND).isEmpty();
    }

    private ListTag blueprints() {
        return data.getList("blueprints", Tag.TAG_COMPOUND);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("shipyard.starhaven.tab_build"), b -> { shipTab = false; enginesTab = false; rebuildWidgets(); })
            .bounds(left + 8, top + 20, 80, 16).build()).active = shipTab || enginesTab;
        addRenderableWidget(Button.builder(Component.translatable("shipyard.starhaven.tab_ship"), b -> { shipTab = true; enginesTab = false; rebuildWidgets(); })
            .bounds(left + 92, top + 20, 80, 16).build()).active = !shipTab || enginesTab;
        // Stage 6D: every engine for the docked ship's class, with real example journeys
        addRenderableWidget(Button.builder(Component.translatable("propulsion.starhaven.tab_engines"), b -> { shipTab = true; enginesTab = true; rebuildWidgets(); })
            .bounds(left + 176, top + 20, 80, 16).build()).active = !enginesTab;
        if (enginesTab) return;
        if (!shipTab) {
            ListTag bps = blueprints();
            if (bps.isEmpty()) return;
            selected = Math.min(selected, bps.size() - 1);
            CompoundTag bp = bps.getCompound(selected);
            name = addRenderableWidget(new EditBox(font, left + 140, top + H - 26, 150, 18, Component.translatable("shipyard.starhaven.ship_name")));
            name.setMaxLength(24);
            name.setHint(Component.translatable("shipyard.starhaven.ship_name"));
            Button build = addRenderableWidget(Button.builder(Component.translatable("shipyard.starhaven.build"),
                b -> act("build", bp.getString("class") + "|" + name.getValue())).bounds(left + W - 104, top + H - 26, 96, 18).build());
            build.active = !bp.contains("problem");
            if (bp.contains("problem")) build.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text(bp.getString("problem"))));
        } else if (data.contains("ship")) {
            CompoundTag s = data.getCompound("ship");
            ListTag installed = s.getList("upgrades", Tag.TAG_STRING);
            for (int i = 0; i < installed.size(); i++) {
                int slot = i;
                String id = installed.getString(i);
                Button b = addRenderableWidget(Button.builder(Component.translatable(id.isEmpty() ? "shipyard.starhaven.slot_empty" : "shipyard.starhaven.remove"),
                    x -> act("remove", Integer.toString(slot))).bounds(left + 150, top + SLOT_Y + i * 22, 54, 18).build());
                b.active = !id.isEmpty();
            }
            ListTag avail = s.getList("available", Tag.TAG_COMPOUND);
            int rows = moduleRows(s);
            moduleScroll = Math.max(0, Math.min(moduleScroll, avail.size() - rows));
            for (int i = 0; i < Math.min(rows, avail.size() - moduleScroll); i++) {
                CompoundTag u = avail.getCompound(i + moduleScroll);
                Button b = addRenderableWidget(Button.builder(Component.translatable("shipyard.starhaven.install"),
                    x -> act("install", u.getString("id"))).bounds(left + W - 66, top + MOD_Y + i * MOD_ROW, 58, 16).build());
                b.active = u.getInt("have") > 0 && !installed.contains(net.minecraft.nbt.StringTag.valueOf(u.getString("id")));
            }
            Button overhaul = addRenderableWidget(Button.builder(Component.translatable("shipyard.starhaven.overhaul"), b -> act("overhaul", ""))
                .bounds(left + W - 104, top + H - 26, 96, 18).build());
            overhaul.active = s.getInt("condition") < 100;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        String dock = data.getString("dock");
        Component dockLine = dock.isEmpty() ? Component.translatable("shipyard.starhaven.no_dock") : Component.translatable("shipyard.starhaven.dock", dock);
        g.drawString(font, UiTheme.fit(font, dockLine.getString(), W - 270), left + 262, top + 24, dock.isEmpty() ? UiTheme.NO_GO : UiTheme.TEXT_DARK, false);
        if (enginesTab) renderEngines(g, mouseX, mouseY);
        else if (!shipTab) renderBuild(g);
        else renderShip(g);
    }

    // ------------------------------------------------------------------ Stage 6D: engines

    private static boolean enginesTab;
    /** 0 = the ship as fitted, 1.. = one engine. */
    private static int engineSel;
    private int engineScroll, engineHeight;
    private static final int ENGINE_ROW = 19;

    /** For screenshots and tests: open on the Engines tab with this row selected (0 = the ship as fitted). */
    public static void showEngines(int row) {
        shipTab = true;
        enginesTab = true;
        engineSel = row;
    }

    private ListTag engineList() {
        return data.getCompound("ship").getCompound("propulsion").getList("engines", Tag.TAG_COMPOUND);
    }

    private void renderEngines(GuiGraphics g, int mouseX, int mouseY) {
        int x = left + 8, y = top + 42, ph = H - 50;
        if (!data.contains("ship")) {
            UiTheme.display(g, x, y, W - 16, ph);
            UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.no_ship"), x + 6, y + 6, W - 28, UiTheme.TEXT_DIM);
            return;
        }
        CompoundTag ship = data.getCompound("ship");
        ListTag engines = engineList();
        // left: the fitted summary, then every engine (green: installed, cyan: you could fit it, orange: not for this hull)
        int lw = 132;
        UiTheme.display(g, x, y, lw, ph);
        engineSel = Math.min(engineSel, engines.size());
        for (int i = 0; i <= engines.size(); i++) {
            int ry = y + 3 + i * ENGINE_ROW;
            if (i == engineSel) g.fill(x + 1, ry - 1, x + lw - 1, ry + ENGINE_ROW - 2, UiTheme.SELECTION);
            if (i == 0) {
                g.drawString(font, UiTheme.fit(font, Component.translatable("propulsion.starhaven.this_ship").getString(), lw - 8), x + 4, ry + 4, UiTheme.CYAN, false);
                continue;
            }
            CompoundTag e = engines.getCompound(i - 1);
            String item = e.getString("item");
            if (!item.isEmpty()) g.renderItem(new ItemStack(item(item)), x + 2, ry);
            else UiTheme.disc(g, x + 10, ry + 8, 4, 0xFFB7C2CC);
            int c = !e.getBoolean("fits") ? UiTheme.ORANGE : e.getBoolean("installed") ? UiTheme.GO : e.getInt("have") > 0 ? UiTheme.CYAN : UiTheme.TEXT_DIM;
            g.drawString(font, UiTheme.fit(font, text(e.getString("name")).getString(), lw - 26), x + 21, ry + 4, c, false);
        }
        // right: the selected sheet, wrapped and scrolled
        int dx = x + lw + 4, dw = left + W - 8 - dx;
        UiTheme.display(g, dx, y, dw, ph);
        ListTag lines = engineSel == 0 ? ship.getCompound("propulsion").getList("fitted", Tag.TAG_COMPOUND)
            : engines.getCompound(engineSel - 1).getList("lines", Tag.TAG_COMPOUND);
        g.enableScissor(dx + 1, y + 1, dx + dw - 1, y + ph - 1);
        int ty = y + 4 - engineScroll;
        if (engineSel == 0) {
            ty = UiTheme.paragraph(g, font, Component.literal(ship.getString("name") + " · " + Component.translatable("ship.starhaven." + ship.getString("class")).getString()),
                dx + 4, ty, dw - 10, UiTheme.TEXT) + 2;
        }
        for (Tag t : lines) {
            CompoundTag l = (CompoundTag) t;
            ty = UiTheme.paragraph(g, font, text(l.getString("t")), dx + 4, ty, dw - 10, l.getInt("c")) + 1;
        }
        if (engineSel == 0) ty = UiTheme.paragraph(g, font, Component.translatable("propulsion.starhaven.pick_engine"), dx + 4, ty + 3, dw - 10, UiTheme.TEXT_DIM);
        engineHeight = ty + engineScroll - (y + 4);
        g.disableScissor();
        int visible = ph - 8;
        if (engineHeight > visible) {
            int barH = Math.max(10, visible * visible / engineHeight);
            int barY = y + 4 + (visible - barH) * engineScroll / Math.max(1, engineHeight - visible);
            g.fill(dx + dw - 3, barY, dx + dw - 1, barY + barH, UiTheme.TEAL);
        }
    }

    private void renderBuild(GuiGraphics g) {
        ListTag bps = blueprints();
        int lx = left + 8, ly = top + 42;
        UiTheme.display(g, lx, ly, 126, H - 74);
        for (int i = 0; i < bps.size(); i++) {
            CompoundTag bp = bps.getCompound(i);
            int y = ly + 6 + i * 34;
            if (i == selected) g.fill(lx + 1, y - 2, lx + 125, y + 30, UiTheme.SELECTION);
            g.drawString(font, Component.translatable("ship.starhaven." + bp.getString("class")), lx + 6, y, UiTheme.CYAN, false);
            g.drawString(font, UiTheme.fit(font, Component.translatable("ship.starhaven." + bp.getString("class") + ".role").getString(), 114),
                lx + 6, y + 11, UiTheme.TEXT_DIM, false);
            g.drawString(font, Component.translatable(bp.contains("problem") ? "shipyard.starhaven.not_ready" : "shipyard.starhaven.ready"),
                lx + 6, y + 21, bp.contains("problem") ? UiTheme.ORANGE : UiTheme.GO, false);
        }
        if (bps.isEmpty()) return;
        CompoundTag bp = bps.getCompound(selected);
        int dx = lx + 132, dw = left + W - 8 - dx;
        UiTheme.display(g, dx, ly, dw, H - 74);
        String cls = bp.getString("class");
        int ty = UiTheme.paragraph(g, font, Component.translatable("ship.starhaven." + cls + ".desc"), dx + 4, ly + 4, dw - 8, UiTheme.TEXT) + 3;
        g.drawString(font, Component.translatable("shipyard.starhaven.requires", Component.translatable("research.starhaven." + bp.getString("research"))),
            dx + 4, ty, bp.getBoolean("researched") ? UiTheme.GO : UiTheme.ORANGE, false);
        ty += 11;
        if (bp.getBoolean("orbitOnly")) {
            g.drawString(font, Component.translatable("shipyard.starhaven.orbit_note"), dx + 4, ty, data.getBoolean("orbit") ? UiTheme.GO : UiTheme.ORANGE, false);
            ty += 11;
        }
        ty += 3;
        for (Tag t : bp.getList("parts", Tag.TAG_COMPOUND)) ty = partRow(g, (CompoundTag) t, dx + 4, ty, dw - 8) - 2;
        if (bp.contains("problem")) UiTheme.paragraph(g, font, text(bp.getString("problem")), dx + 4, ty + 2, dw - 8, UiTheme.NO_GO);
    }

    private void renderShip(GuiGraphics g) {
        int x = left + 8, y = top + 42;
        if (!data.contains("ship")) {
            UiTheme.display(g, x, y, W - 16, H - 74);
            UiTheme.paragraph(g, font, Component.translatable("shipyard.starhaven.no_ship_help"), x + 6, y + 6, W - 28, UiTheme.TEXT_DIM);
            return;
        }
        CompoundTag s = data.getCompound("ship");
        UiTheme.display(g, x, y, 200, H - 74);
        g.drawString(font, s.getString("name") + " · " + Component.translatable("ship.starhaven." + s.getString("class")).getString(), x + 4, y + 4, UiTheme.CYAN, false);
        g.drawString(font, Component.translatable("dock.starhaven.ship_fuel", s.getInt("fuel"), s.getInt("capacity")), x + 4, y + 16, UiTheme.TEXT, false);
        // Upgrade slots
        ListTag installed = s.getList("upgrades", Tag.TAG_STRING);
        g.drawString(font, Component.translatable("shipyard.starhaven.slots", installed.size()), x + 4, y + 29, UiTheme.TEXT_DIM, false);
        for (int i = 0; i < installed.size(); i++) {
            String id = installed.getString(i);
            int ry = top + SLOT_Y + i * 22;
            UiTheme.slot(g, x + 4, ry);
            if (!id.isEmpty()) {
                Upgrade u = Upgrade.valueOf(id.toUpperCase());
                g.renderItem(new ItemStack(u.item()), x + 5, ry + 1);
                g.drawString(font, UiTheme.fit(font, u.effect().getString(), 112), x + 26, ry + 5, UiTheme.GO, false);
            } else {
                g.drawString(font, Component.translatable("shipyard.starhaven.slot_empty"), x + 26, ry + 5, UiTheme.TEXT_DIM, false);
            }
        }
        // Hull and overhaul
        int hy = top + H - 66;
        int cond = s.getInt("condition");
        g.drawString(font, Component.translatable("dock.starhaven.ship_hull", cond), x + 4, hy, cond < 40 ? UiTheme.ORANGE : UiTheme.TEXT, false);
        UiTheme.bar(g, x + 4, hy + 11, 190, 6, cond / 100.0, cond < 40 ? UiTheme.ORANGE : UiTheme.GO);
        // Modules you carry
        int ax = x + 206, aw = left + W - 8 - ax;
        UiTheme.display(g, ax, y, aw, H - 74);
        g.drawString(font, Component.translatable("shipyard.starhaven.modules"), ax + 4, y + 4, UiTheme.CYAN, false);
        ListTag avail = s.getList("available", Tag.TAG_COMPOUND);
        int rows = moduleRows(s);
        for (int i = 0; i < Math.min(rows, avail.size() - moduleScroll); i++) {
            CompoundTag u = avail.getCompound(i + moduleScroll);
            int ry = top + MOD_Y + i * MOD_ROW;
            Upgrade up = Upgrade.valueOf(u.getString("id").toUpperCase());
            // How many you carry is the count on the icon; the text stops before the Install button.
            ItemStack icon = new ItemStack(up.item(), Math.max(1, u.getInt("have")));
            g.renderItem(icon, ax + 4, ry);
            if (u.getInt("have") > 1) g.renderItemDecorations(font, icon, ax + 4, ry);
            int textW = left + W - 66 - 4 - (ax + 22);
            g.drawString(font, UiTheme.fit(font, up.effect().getString(), textW), ax + 22, ry + 4, u.getInt("have") > 0 ? UiTheme.TEXT : UiTheme.TEXT_DIM, false);
        }
        if (avail.size() > rows) {
            // scroll hint: "▲▼ 3–6 of 11" under the list
            String more = (moduleScroll + 1) + "–" + Math.min(avail.size(), moduleScroll + rows) + " / " + avail.size() + "  ▲▼";
            g.drawString(font, more, ax + aw - 4 - font.width(more), top + MOD_Y + rows * MOD_ROW, UiTheme.TEXT_DIM, false);
        }
        ListTag cost = s.getList("overhaul", Tag.TAG_COMPOUND);
        // Overhaul cost at the bottom of the column, each row fully inside the panel.
        int cy = costTop(s) + 12;
        if (!cost.isEmpty()) {
            g.drawString(font, Component.translatable("shipyard.starhaven.overhaul_cost"), ax + 4, cy - 12, UiTheme.TEXT_DIM, false);
            for (Tag t : cost) cy = partRow(g, (CompoundTag) t, ax + 4, cy, aw - 8) - 2;
        }
    }

    /** Top of the overhaul-cost block (its label) in the right column. */
    private int costTop(CompoundTag s) {
        int n = s.getList("overhaul", Tag.TAG_COMPOUND).size();
        return n == 0 ? top + H - 32 : top + 42 + H - 74 - 14 - 14 * (n - 1) - 12;
    }

    /** How many module rows fit above the overhaul cost (one line kept for the scroll hint). */
    private int moduleRows(CompoundTag s) {
        int space = costTop(s) - 4 - (top + MOD_Y);
        int rows = Math.max(1, space / MOD_ROW);
        if (s.getList("available", Tag.TAG_COMPOUND).size() > rows) rows = Math.max(1, (space - 10) / MOD_ROW);
        return rows;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (enginesTab) {
            engineScroll = Math.max(0, Math.min(Math.max(0, engineHeight - (H - 58)), engineScroll - (int) (dy * 12)));
            return true;
        }
        if (shipTab && data.contains("ship")) {
            moduleScroll = Math.max(0, moduleScroll - (int) Math.signum(dy));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (enginesTab || !shipTab || !data.contains("ship")) return;
        // Full name and effect of any upgrade under the mouse (the rows shorten long text).
        CompoundTag s = data.getCompound("ship");
        Upgrade hover = null;
        ListTag installed = s.getList("upgrades", Tag.TAG_STRING);
        for (int i = 0; i < installed.size(); i++) {
            int ry = top + SLOT_Y + i * 22;
            if (!installed.getString(i).isEmpty() && mouseX >= left + 12 && mouseX < left + 146 && mouseY >= ry && mouseY < ry + 18) {
                hover = Upgrade.valueOf(installed.getString(i).toUpperCase());
            }
        }
        ListTag avail = s.getList("available", Tag.TAG_COMPOUND);
        int ax = left + 214, rows = moduleRows(s);
        for (int i = 0; i < Math.min(rows, avail.size() - moduleScroll); i++) {
            int ry = top + MOD_Y + i * MOD_ROW;
            if (mouseX >= ax && mouseX < left + W - 66 && mouseY >= ry && mouseY < ry + MOD_ROW) {
                hover = Upgrade.valueOf(avail.getCompound(i + moduleScroll).getString("id").toUpperCase());
            }
        }
        if (hover != null) {
            java.util.List<Component> lines = new java.util.ArrayList<>();
            lines.add(new ItemStack(hover.item()).getHoverName().copy().withStyle(net.minecraft.ChatFormatting.AQUA));
            lines.add(hover.effect());
            if (!hover.fits(ShipClass.valueOf(s.getString("class").toUpperCase()))) {
                lines.add(Component.translatable("shipyard.starhaven.does_not_fit").withStyle(net.minecraft.ChatFormatting.GOLD));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (enginesTab && data.contains("ship")) {
            int x = left + 8, y = top + 42;
            for (int i = 0; i <= engineList().size(); i++) {
                int ry = y + 3 + i * ENGINE_ROW;
                if (mx >= x && mx < x + 132 && my >= ry - 1 && my < ry + ENGINE_ROW - 1) {
                    engineSel = i;
                    engineScroll = 0;
                    return true;
                }
            }
        }
        if (!shipTab) {
            int lx = left + 8, ly = top + 42;
            for (int i = 0; i < blueprints().size(); i++) {
                int y = ly + 6 + i * 34;
                if (mx >= lx && mx < lx + 126 && my >= y - 2 && my < y + 30) {
                    selected = i;
                    rebuildWidgets();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}

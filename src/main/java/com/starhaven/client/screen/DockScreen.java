package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Docking Port screen: the dock's (and its station's) name, the fuel depot of connected tanks, power and charging,
 * whether each spacecraft fits on the pad, and the ship docked here with buttons to refuel it or to return its fuel.
 */
public class DockScreen extends PanelScreen {

    private static final int W = 320, H = 222;
    private EditBox dockName, stationName;

    public DockScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.docking_port"), Panels.DOCK, data, W, H);
    }

    @Override
    protected void init() {
        super.init();
        dockName = addRenderableWidget(new EditBox(font, left + 60, top + 22, 160, 14, Component.translatable("dock.starhaven.name")));
        dockName.setMaxLength(32);
        dockName.setValue(data.getString("name"));
        addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.rename"), b -> act("rename", dockName.getValue()))
            .bounds(left + 226, top + 21, 86, 16).build());
        if (!data.getString("station").isEmpty()) {
            stationName = addRenderableWidget(new EditBox(font, left + 60, top + 40, 160, 14, Component.translatable("dock.starhaven.station")));
            stationName.setMaxLength(32);
            stationName.setValue(data.getString("station"));
            addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.rename"), b -> act("rename_station", stationName.getValue()))
                .bounds(left + 226, top + 39, 86, 16).build());
        }
        // Stage 5 landing pads: who may land here (owner only), shown next to the name
        Button access = addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.access_button",
                Component.translatable("dock.starhaven.access." + data.getString("access"))), b -> act("access", ""))
            .bounds(left + W - 94, top + 4, 88, 14).build());
        access.active = data.getBoolean("manageable");
        if (data.getBoolean("surface")) {
            // Stage 7K: establish this pad as a destination of landing-pad trips (and name it) on its own page
            Button pad = addRenderableWidget(Button.builder(Component.translatable(data.getBoolean("established") ? "dock.starhaven.pad_trips_on"
                : "dock.starhaven.pad_trips"), b -> minecraft.setScreen(new PadScreen(data))).bounds(left + W - 186, top + 4, 88, 14).build());
            pad.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(data.getBoolean("established")
                ? "dock.starhaven.pad_trips_on_tip" : "dock.starhaven.pad_trips_tip")));
        }
        access.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("dock.starhaven.access_help",
            data.getString("owner").isEmpty() ? "—" : data.getString("owner"))));
        boolean ship = data.contains("ship");
        Button refuel = addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.refuel"), b -> act("refuel", ""))
            .bounds(left + 8, top + H - 26, 148, 18).build());
        Button unload = addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.unload"), b -> act("unload", ""))
            .bounds(left + 164, top + H - 26, 148, 18).build());
        if (!ship && data.contains("nearby")) {
            CompoundTag n = data.getCompound("nearby");
            Button taxi = addRenderableWidget(Button.builder(Component.translatable("dock.starhaven.taxi"), b -> act("taxi", ""))
                .bounds(left + W - 150, top + H - 56, 140, 16).build());
            taxi.active = n.getBoolean("fits") && n.getBoolean("allowed") && n.getInt("fuel") >= 5;
            taxi.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(
                !n.getBoolean("allowed") ? "dock.starhaven.taxi_tip_private" : !n.getBoolean("fits") ? "dock.starhaven.taxi_tip_blocked"
                    : n.getInt("fuel") < 5 ? "dock.starhaven.taxi_tip_fuel" : "dock.starhaven.taxi_tip")));
        }
        refuel.active = ship && data.getInt("tankFuel") > 0;
        unload.active = ship && data.getCompound("ship").getInt("fuel") > 0 && data.getInt("room") > 0;
        if (data.contains("bay")) {
            // Stage 6: an Odyssey hangar bay - service from the ship's reserves, fuel returned to the ship's tanks
            CompoundTag bay = data.getCompound("bay");
            Button service = addRenderableWidget(Button.builder(Component.translatable(bay.getBoolean("service") ? "dock.starhaven.bay_service_on"
                : "dock.starhaven.bay_service_off"), b -> act("service", "")).bounds(left + 10, top + 106, 140, 14).build());
            service.active = bay.getBoolean("crew");
            service.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("dock.starhaven.bay_service_help",
                bay.getInt("fuelRate"), bay.getInt("oxygenRate"))));
            if (data.getInt("tanks") == 0) unload.active = ship && data.getCompound("ship").getInt("fuel") > 0 && bay.getInt("fuel") < bay.getInt("fuelCapacity");
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.drawString(font, Component.translatable("dock.starhaven.name"), left + 8, top + 25, UiTheme.TEXT_DARK, false);
        if (!data.getString("station").isEmpty()) g.drawString(font, Component.translatable("dock.starhaven.station"), left + 8, top + 43, UiTheme.TEXT_DARK, false);
        int y = top + 60;
        // Fuel depot
        UiTheme.display(g, left + 6, y, 150, 62);
        int tanks = data.getInt("tanks"), fuel = data.getInt("tankFuel"), cap = Math.max(1, data.getInt("tankCapacity"));
        if (data.contains("bay")) {
            CompoundTag bay = data.getCompound("bay");
            g.drawString(font, UiTheme.fit(font, Component.translatable("dock.starhaven.bay_title", bay.getString("ship"), bay.getInt("number")).getString(), 142),
                left + 10, y + 4, UiTheme.CYAN, false);
            int bf = bay.getInt("fuel"), bfc = Math.max(1, bay.getInt("fuelCapacity")), bo = bay.getInt("oxygen"), boc = Math.max(1, bay.getInt("oxygenCapacity"));
            g.drawString(font, Component.translatable("dock.starhaven.bay_reserves", String.format("%,d", bf), String.format("%,d", bo)), left + 10, y + 15, UiTheme.TEXT, false);
            UiTheme.bar(g, left + 10, y + 25, 140, 3, bf / (double) bfc, UiTheme.ORANGE);
            UiTheme.bar(g, left + 10, y + 30, 140, 3, bo / (double) boc, 0xFF8FE3FF);
            g.drawString(font, UiTheme.fit(font, Component.translatable("dock.starhaven.bay_last", bay.getInt("lastFuel"), bay.getInt("lastOxygen"),
                bay.getInt("maxWidth")).getString(), 142), left + 10, y + 36, UiTheme.TEXT_DIM, false);
        } else {
        g.drawString(font, Component.translatable("dock.starhaven.depot"), left + 10, y + 4, UiTheme.CYAN, false);
        if (tanks == 0) {
            UiTheme.paragraph(g, font, Component.translatable("dock.starhaven.no_tanks_help"), left + 10, y + 16, 140, UiTheme.TEXT_DIM);
        } else {
            g.drawString(font, Component.translatable("dock.starhaven.tanks", tanks), left + 10, y + 16, UiTheme.TEXT, false);
            UiTheme.bar(g, left + 10, y + 28, 140, 7, fuel / (double) cap, UiTheme.ORANGE);
            g.drawString(font, String.format("%,d / %,d", fuel, data.getInt("tankCapacity")), left + 10, y + 39, UiTheme.TEXT, false);
        }
        }
        // Power and pad
        UiTheme.display(g, left + 162, y, 152, 62);
        g.drawString(font, Component.translatable("dock.starhaven.power", data.getLong("gen"), data.getLong("use")), left + 166, y + 4, UiTheme.TEXT, false);
        g.drawString(font, Component.translatable(data.getBoolean("charging") ? "dock.starhaven.charging" : "dock.starhaven.not_charging"),
            left + 166, y + 15, data.getBoolean("charging") ? UiTheme.GO : UiTheme.TEXT_DIM, false);
        g.drawString(font, Component.translatable("dock.starhaven.pad"), left + 166, y + 28, UiTheme.CYAN, false);
        int py = y + 39;
        if (data.contains("ship")) {
            // The pad is taken by the docked ship: say so instead of listing every class as blocked.
            UiTheme.paragraph(g, font, Component.translatable("dock.starhaven.pad_in_use"), left + 166, py, 144, UiTheme.TEXT_DIM);
        } else for (ShipClass c : ShipClass.values()) {
            if (c == ShipClass.ODYSSEY) continue;   // never docks
            boolean clear = data.getBoolean("clear_" + c.id());
            g.drawString(font, (clear ? "✔ " : "✖ ") + c.displayName().getString(), left + 166 + (c.ordinal() % 2) * 72, py + (c.ordinal() / 2) * 10,
                clear ? UiTheme.GO : UiTheme.ORANGE, false);
        }
        // Docked ship
        y += 68;
        UiTheme.display(g, left + 6, y, W - 12, H - 30 - (y - top) - 4);
        if (!data.contains("ship")) {
            if (data.contains("nearby")) {
                // a ship landed beside the pad instead of on it: say so, and offer the hop across
                CompoundTag n = data.getCompound("nearby");
                UiTheme.paragraph(g, font, Component.translatable("dock.starhaven.ship_nearby", n.getString("name"), n.getInt("dist")),
                    left + 10, y + 4, W - 20, UiTheme.ORANGE);
                return;
            }
            UiTheme.paragraph(g, font, Component.translatable("dock.starhaven.empty_help"), left + 10, y + 4, W - 20, UiTheme.TEXT_DIM);
            return;
        }
        CompoundTag s = data.getCompound("ship");
        g.drawString(font, Component.translatable("dock.starhaven.docked", s.getString("name"),
            Component.translatable("ship.starhaven." + s.getString("class"))), left + 10, y + 4, UiTheme.CYAN, false);
        int sf = s.getInt("fuel"), sc = Math.max(1, s.getInt("capacity"));
        g.drawString(font, Component.translatable("dock.starhaven.ship_fuel", sf, sc), left + 10, y + 16, UiTheme.TEXT, false);
        UiTheme.bar(g, left + 160, y + 17, W - 176, 6, sf / (double) sc, UiTheme.ORANGE);
        g.drawString(font, Component.translatable("dock.starhaven.ship_hull", s.getInt("condition")), left + 10, y + 28,
            s.getInt("condition") < 40 ? UiTheme.ORANGE : UiTheme.TEXT, false);
        if (s.contains("energy")) {
            int e = s.getInt("energy"), ec = Math.max(1, s.getInt("energyCapacity"));
            g.drawString(font, Component.translatable("dock.starhaven.ship_energy", String.format("%,d", e), String.format("%,d", ec)),
                left + 10, y + 40, UiTheme.TEXT, false);
            UiTheme.bar(g, left + 160, y + 41, W - 176, 6, e / (double) ec, 0xFF5BC8F5);
        }
    }
}

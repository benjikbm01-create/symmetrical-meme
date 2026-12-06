package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiPanelScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Docking Port (Stage 7): the pad from the side with the docked ship (its tank at its fuel level), the dock's and
 * station's names, who may land here, the fuel depot of connected tanks (or the Odyssey bay's reserves), power and
 * charging, which craft fit on the pad (✓/✗ with the class name), and the ship docked here with refuel / return-fuel
 * buttons (each says why it is unavailable). Same panel data and actions as before.
 */
public class DockScreen extends UiPanelScreen {

    private static final String K = "screen.starhaven.ui.dock.";
    private String typedName, typedStation;

    public DockScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.docking_port"), Panels.DOCK, data);
    }

    private boolean ship() {
        return data.contains("ship");
    }

    private CompoundTag s() {
        return data.getCompound("ship");
    }

    private static String n(long v) {
        return String.format("%,d", v);
    }

    private boolean canRefuel() {
        return ship() && data.getInt("tankFuel") > 0;
    }

    private boolean canUnload() {
        if (data.contains("bay") && data.getInt("tanks") == 0) {
            CompoundTag bay = data.getCompound("bay");
            return ship() && s().getInt("fuel") > 0 && bay.getInt("fuel") < bay.getInt("fuelCapacity");
        }
        return ship() && s().getInt("fuel") > 0 && data.getInt("room") > 0;
    }

    @Override
    protected UiNode build(Ui ui) {
        UiButton access = new UiButton(() -> Component.translatable("dock.starhaven.access_button",
            Component.translatable("dock.starhaven.access." + data.getString("access"))), () -> act("access", ""))
            .kind(UiButton.Kind.LIGHT).icon("lock").enabledWhen(() -> data.getBoolean("manageable")).id("access");
        access.tooltip(() -> Component.translatable("dock.starhaven.access_help", data.getString("owner").isEmpty() ? "—" : data.getString("owner")));
        UiNode title = Parts.titleBar(this.title, () -> Component.literal(data.getString("name")),
            new Chip(() -> Component.translatable(ship() ? K + "chip_docked" : K + "chip_free"), () -> ship() ? "ship" : "check",
                () -> ship() ? Tone.ACCENT : Tone.GOOD), access);

        // names
        UiTextField name = new UiTextField(ui, Component.translatable("dock.starhaven.name"), typedName != null ? typedName : data.getString("name"), 32)
            .onChange(v -> typedName = v);
        name.id("name");
        Flex names = Flex.col(3, Flex.row(4,
            Text.of(Component.translatable("dock.starhaven.name")).tone(Tone.DIM).width(Parts.widest(ui, Component.translatable("dock.starhaven.name"),
                Component.translatable("dock.starhaven.station"))).align(Flex.Align.CENTER),
            name.grow(1),
            new UiButton(() -> Component.translatable("dock.starhaven.rename"), () -> act("rename", name.value())).kind(UiButton.Kind.LIGHT).id("rename")));
        if (!data.getString("station").isEmpty()) {
            UiTextField station = new UiTextField(ui, Component.translatable("dock.starhaven.station"),
                typedStation != null ? typedStation : data.getString("station"), 32).onChange(v -> typedStation = v);
            station.id("station");
            names.add(Flex.row(4,
                Text.of(Component.translatable("dock.starhaven.station")).tone(Tone.DIM).width(Parts.widest(ui, Component.translatable("dock.starhaven.name"),
                    Component.translatable("dock.starhaven.station"))).align(Flex.Align.CENTER),
                station.grow(1),
                new UiButton(() -> Component.translatable("dock.starhaven.rename"), () -> act("rename_station", station.value())).kind(UiButton.Kind.LIGHT)
                    .id("rename_station")));
        }

        // the pad picture
        UiNode picture = new Frame(Frame.Style.GRID, new Paint(120, 50, (u, g, x, y, w, h, mx, my, pt) -> CraftPictures.pad(g, x, y, w, h, ship(),
            s().getInt("fuel") / (double) Math.max(1, s().getInt("capacity")), s().getInt("condition") / 100.0, data.getBoolean("charging"),
            minecraft.level.getGameTime() + pt)).says(() -> ship() ? Component.translatable("dock.starhaven.docked", s().getString("name"),
            Component.translatable("ship.starhaven." + s().getString("class"))) : Component.translatable("dock.starhaven.empty_help")).grow(1))
            .pad(5).grow(2).min(100, 50);

        UiNode row = Flex.row(5, picture, depot(ui).grow(2), power(ui).grow(2)).grow(1).min(0, 50);
        UiNode shipCard = new Frame(Frame.Style.DISPLAY, shipCard(ui));

        FlowRow buttons = new FlowRow(4);
        UiButton refuel = new UiButton(() -> Component.translatable("dock.starhaven.refuel"), () -> act("refuel", "")).icon("fuel")
            .enabledWhen(this::canRefuel).id("refuel");
        refuel.tooltip(() -> canRefuel() ? null : Component.translatable(!ship() ? K + "why_no_ship" : K + "why_no_depot_fuel"));
        UiButton unload = new UiButton(() -> Component.translatable("dock.starhaven.unload"), () -> act("unload", "")).kind(UiButton.Kind.LIGHT)
            .icon("down").enabledWhen(this::canUnload).id("unload");
        unload.tooltip(() -> canUnload() ? null : Component.translatable(!ship() ? K + "why_no_ship" : s().getInt("fuel") <= 0 ? K + "why_ship_empty"
            : K + "why_no_room"));
        buttons.add(refuel).add(unload);
        if (data.getBoolean("surface")) {
            // Stage 7K: establish this pad as a destination of landing-pad trips (and name it) on its own page
            boolean on = data.getBoolean("established");
            UiButton pad = new UiButton(() -> Component.translatable(on ? "dock.starhaven.pad_trips_on" : "dock.starhaven.pad_trips"),
                () -> minecraft.setScreen(new PadScreen(data))).kind(UiButton.Kind.LIGHT).icon("ship").id("pad_trips");
            pad.tooltip(() -> Component.translatable(on ? "dock.starhaven.pad_trips_on_tip" : "dock.starhaven.pad_trips_tip"));
            buttons.add(pad);
        }
        if (!ship() && data.contains("nearby")) {
            CompoundTag nb = data.getCompound("nearby");
            boolean ok = nb.getBoolean("fits") && nb.getBoolean("allowed") && nb.getInt("fuel") >= 5;
            UiButton taxi = new UiButton(() -> Component.translatable("dock.starhaven.taxi"), () -> act("taxi", "")).kind(UiButton.Kind.LIGHT)
                .icon("ship").enabledWhen(() -> ok).id("taxi");
            taxi.tooltip(() -> Component.translatable(!nb.getBoolean("allowed") ? "dock.starhaven.taxi_tip_private" : !nb.getBoolean("fits")
                ? "dock.starhaven.taxi_tip_blocked" : nb.getInt("fuel") < 5 ? "dock.starhaven.taxi_tip_fuel" : "dock.starhaven.taxi_tip"));
            buttons.add(taxi);
        }
        if (data.contains("bay")) {
            CompoundTag bay = data.getCompound("bay");
            UiButton service = new UiButton(() -> Component.translatable(bay.getBoolean("service") ? "dock.starhaven.bay_service_on"
                : "dock.starhaven.bay_service_off"), () -> act("service", "")).kind(UiButton.Kind.LIGHT).icon("gear")
                .enabledWhen(() -> bay.getBoolean("crew")).id("service");
            service.tooltip(() -> Component.translatable("dock.starhaven.bay_service_help", bay.getInt("fuelRate"), bay.getInt("oxygenRate")));
            buttons.add(service);
        }
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, names, row, shipCard, buttons));
    }

    /** The fuel depot of connected tanks, or the Odyssey bay's reserves. */
    private UiNode depot(Ui ui) {
        ScrollBox col = new ScrollBox(3);
        if (data.contains("bay")) {
            CompoundTag bay = data.getCompound("bay");
            int bf = bay.getInt("fuel"), bfc = Math.max(1, bay.getInt("fuelCapacity")), bo = bay.getInt("oxygen"), boc = Math.max(1, bay.getInt("oxygenCapacity"));
            col.add(Text.of(Component.translatable("dock.starhaven.bay_title", bay.getString("ship"), bay.getInt("number"))).tone(Tone.ACCENT).lines(2));
            col.add(gauge("fuel", UiColors.ORANGE, Component.translatable(K + "fuel"), bf / (double) bfc, Component.translatable(K + "amount", n(bf), n(bfc))));
            col.add(gauge("o2", 0xFF8FE3FF, Component.translatable(K + "oxygen"), bo / (double) boc, Component.translatable(K + "amount", n(bo), n(boc))));
            col.add(Text.of(Component.translatable("dock.starhaven.bay_last", bay.getInt("lastFuel"), bay.getInt("lastOxygen"), bay.getInt("maxWidth")))
                .tone(Tone.DIM).wrap());
        } else {
            int tanks = data.getInt("tanks"), fuel = data.getInt("tankFuel"), cap = Math.max(1, data.getInt("tankCapacity"));
            col.add(Text.of(Component.translatable("dock.starhaven.depot")).tone(Tone.ACCENT));
            if (tanks == 0) {
                col.add(Text.of(Component.translatable("dock.starhaven.no_tanks_help")).tone(Tone.DIM).wrap());
            } else {
                col.add(Text.of(Component.translatable("dock.starhaven.tanks", tanks)));
                col.add(gauge("fuel", UiColors.ORANGE, Component.translatable(K + "fuel"), fuel / (double) cap,
                    Component.translatable(K + "amount", n(fuel), n(data.getInt("tankCapacity")))));
            }
        }
        return new Frame(Frame.Style.DISPLAY, col.id("depot"));
    }

    /** Power and charging, and which craft fit on the pad. */
    private UiNode power(Ui ui) {
        ScrollBox col = new ScrollBox(3);
        col.add(Flex.row(4, Icon.of("bolt", UiColors.ORANGE).align(Flex.Align.CENTER),
            Text.of(Component.translatable("dock.starhaven.power", data.getLong("gen"), data.getLong("use"))).wrap().grow(1)));
        boolean charging = data.getBoolean("charging");
        col.add(Flex.row(4, Icon.of(charging ? "check" : "minus", charging ? UiColors.good() : 0xFF92A9B8).align(Flex.Align.CENTER),
            Text.of(Component.translatable(charging ? "dock.starhaven.charging" : "dock.starhaven.not_charging")).tone(charging ? Tone.GOOD : Tone.DIM).grow(1)));
        col.add(Text.of(Component.translatable("dock.starhaven.pad")).tone(Tone.ACCENT));
        if (ship()) {
            col.add(Text.of(Component.translatable("dock.starhaven.pad_in_use")).tone(Tone.DIM).wrap());
        } else {
            FlowRow fits = new FlowRow(6);
            for (ShipClass c : ShipClass.values()) {
                if (c == ShipClass.ODYSSEY) continue;   // never docks
                boolean clear = data.getBoolean("clear_" + c.id());
                fits.add(Flex.row(2, Icon.of(clear ? "check" : "cross", clear ? UiColors.good() : UiColors.warn())
                        .says(() -> Component.translatable(clear ? K + "fits" : K + "blocked", c.displayName())).align(Flex.Align.CENTER),
                    Text.of(c.displayName()).tone(clear ? Tone.GOOD : Tone.WARN)));
            }
            col.add(fits);
        }
        return new Frame(Frame.Style.DISPLAY, col.id("power"));
    }

    private UiNode shipCard(Ui ui) {
        if (!ship()) {
            if (data.contains("nearby")) {
                CompoundTag nb = data.getCompound("nearby");
                return Flex.row(4, Icon.of("warning", UiColors.warn()).align(Flex.Align.START),
                    Text.of(Component.translatable("dock.starhaven.ship_nearby", nb.getString("name"), nb.getInt("dist"))).wrap().tone(Tone.WARN).grow(1));
            }
            return Flex.row(4, Icon.of("info", UiColors.TEAL).align(Flex.Align.START),
                Text.of(Component.translatable("dock.starhaven.empty_help")).wrap().tone(Tone.DIM).grow(1));
        }
        CompoundTag s = s();
        int sf = s.getInt("fuel"), sc = Math.max(1, s.getInt("capacity")), cond = s.getInt("condition");
        Flex col = Flex.col(3,
            Text.of(Component.translatable("dock.starhaven.docked", s.getString("name"), Component.translatable("ship.starhaven." + s.getString("class"))))
                .tone(Tone.ACCENT),
            gauge("fuel", UiColors.ORANGE, Component.translatable(K + "fuel"), sf / (double) sc, Component.translatable(K + "amount", n(sf), n(sc))),
            gauge("hull", cond < 40 ? UiColors.warn() : UiColors.good(), Component.translatable(K + "hull"), cond / 100.0,
                Component.translatable(K + "percent", cond)));
        if (s.contains("energy")) {
            int e = s.getInt("energy"), ec = Math.max(1, s.getInt("energyCapacity"));
            col.add(gauge("battery", 0xFF5BC8F5, Component.translatable(K + "energy"), e / (double) ec, Component.translatable(K + "amount", n(e), n(ec))));
        }
        return col;
    }

    private UiNode gauge(String icon, int colour, Component label, double fill, Component value) {
        return Parts.gaugeRow(icon, colour, label, Parts.widest(ui, Component.translatable(K + "fuel"), Component.translatable(K + "hull"),
                Component.translatable(K + "energy"), Component.translatable(K + "oxygen")),
            new Bar(() -> fill, () -> colour).says(() -> Component.empty().append(label).append(": ").append(value)), () -> value, "99,999 / 99,999");
    }
}

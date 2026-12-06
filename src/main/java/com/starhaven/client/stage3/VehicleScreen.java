package com.starhaven.client.stage3;

import com.starhaven.client.screen.CraftPictures;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleMenu;
import com.starhaven.vehicle.VehicleUpgrade;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Rover / exosuit / submersible screen (Stage 7): the vehicle from the side with its battery and headlights, the battery
 * gauge and whether it charges, cab air, the three buttons (lights, recover, pack — each says why when it cannot be
 * used), the upgrade slots with what each installed upgrade does, the cargo hold and the inventory. Same menu, slots and
 * buttons as before.
 */
public class VehicleScreen extends UiMenuScreen<VehicleMenu> {

    private static final String K = "screen.starhaven.ui.vehicle.";

    public VehicleScreen(VehicleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private void click(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private boolean flag(int f) {
        return (menu.flags() & f) != 0;
    }

    private double battery() {
        return menu.energy() / (double) menu.capacity();
    }

    private boolean hasLights() {
        return menu.kind() == 0 || menu.kind() == 2;
    }

    private Component chargeState() {
        return flag(VehicleMenu.FLAG_CHARGING) ? Component.translatable("vehicle.starhaven.charging")
            : menu.energy() == 0 ? Component.translatable("vehicle.starhaven.flat") : Component.translatable("vehicle.starhaven.not_charging");
    }

    private Tone chargeTone() {
        return flag(VehicleMenu.FLAG_CHARGING) ? Tone.GOOD : menu.energy() == 0 ? Tone.BAD : Tone.DIM;
    }

    private Component upgradeEffects() {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        boolean any = false;
        for (int i = 0; i < VehicleEntity.UPGRADE_SLOTS; i++) {
            VehicleUpgrade u = VehicleUpgrade.of(menu.slots.get(i).getItem());
            if (u == null) continue;
            if (any) out.append("\n");
            out.append("• ").append(u.effect());
            any = true;
        }
        return any ? out : Component.translatable(menu.garage() ? K + "no_upgrades" : K + "upgrades_garage_only");
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = Parts.titleBar(this.title, null,
            new Chip(() -> Component.translatable(flag(VehicleMenu.FLAG_AIR) ? K + "air_on" : K + "air_off"),
                () -> "air", () -> flag(VehicleMenu.FLAG_AIR) ? Tone.GOOD : Tone.WARN),
            new Chip(() -> Component.translatable(flag(VehicleMenu.FLAG_CHARGING) ? K + "chip_charging" : menu.energy() == 0 ? K + "chip_flat" : K + "chip_battery",
                Math.round(battery() * 100)), () -> "battery", this::chargeTone));

        UiNode picture = new Paint(120, 50, (u, g, x, y, w, h, mx, my, pt) ->
            CraftPictures.vehicle(g, x, y, w, h, menu.kind(), battery(), flag(VehicleMenu.FLAG_LIGHTS), minecraft.level.getGameTime() + pt))
            .says(this::chargeState).grow(1).max(9999, 64);

        int labelW = Parts.widest(ui, Component.translatable(K + "battery"));
        UiNode batteryRow = Parts.gaugeRow("battery", 0xFF5BC8F5, Component.translatable(K + "battery"), labelW,
            new Bar(this::battery, () -> battery() < 0.1 ? UiColors.bad() : 0xFF5BC8F5)
                .says(() -> Component.translatable("vehicle.starhaven.battery", String.format("%,d", menu.energy()), String.format("%,d", menu.capacity()))),
            () -> Component.translatable(K + "energy", String.format("%,d", menu.energy()), String.format("%,d", menu.capacity())), "99,999 / 99,999 E");
        UiNode chargeLine = Flex.row(4, new Icon(() -> flag(VehicleMenu.FLAG_CHARGING) ? "bolt" : menu.energy() == 0 ? "warning" : "power",
                () -> chargeTone().fill()).align(Flex.Align.START),
            Text.of(this::chargeState).wrap().tone(this::chargeTone).grow(1));

        UiButton lights = new UiButton(() -> Component.translatable(flag(VehicleMenu.FLAG_LIGHTS) ? "vehicle.starhaven.lights_on" : "vehicle.starhaven.lights_off"),
            () -> click(VehicleMenu.BUTTON_LIGHTS)).kind(UiButton.Kind.LIGHT).icon("sun").id("lights");
        UiButton recover = new UiButton(() -> Component.translatable("vehicle.starhaven.recover"), () -> click(VehicleMenu.BUTTON_RECOVER))
            .kind(UiButton.Kind.LIGHT).icon("reset").id("recover");
        recover.tooltip(() -> Component.translatable("vehicle.starhaven.recover_help"));
        UiButton pack = new UiButton(() -> Component.translatable("vehicle.starhaven.pack"), () -> click(VehicleMenu.BUTTON_PACK))
            .kind(UiButton.Kind.LIGHT).icon("tank").enabledWhen(() -> flag(VehicleMenu.FLAG_PACKABLE)).id("pack");
        pack.tooltip(() -> Component.translatable(!menu.garage() ? "vehicle.starhaven.pack_garage"
            : flag(VehicleMenu.FLAG_PACKABLE) ? "vehicle.starhaven.pack_help" : "vehicle.starhaven.pack_research"));
        FlowRow buttons = new FlowRow(4);
        if (hasLights()) buttons.add(lights);
        buttons.add(recover).add(pack);

        UiNode upgrades = Flex.col(2,
            Text.of(Component.translatable(menu.garage() ? "vehicle.starhaven.upgrades" : "vehicle.starhaven.upgrades_garage")).tone(Tone.DIM),
            Flex.row(6, new SlotGrid(slots(0, VehicleEntity.UPGRADE_SLOTS), VehicleEntity.UPGRADE_SLOTS, 0).align(Flex.Align.START),
                Text.of(this::upgradeEffects).wrap().lines(3).tone(Tone.NORMAL).grow(1)));

        UiNode top = new Frame(Frame.Style.GRID, picture).pad(6, 4).grow(compact ? 0 : 1).min(0, 50);
        UiNode info = Flex.col(3, batteryRow, chargeLine, buttons, upgrades);

        int cargoFrom = VehicleEntity.UPGRADE_SLOTS, cargoTo = VehicleEntity.UPGRADE_SLOTS + VehicleEntity.MAX_CARGO;
        Flex cargo = Flex.col(2,
            Text.of(() -> Component.translatable("vehicle.starhaven.cargo", menu.cargoSlots())).tone(Tone.DIM),
            new SlotGrid(slots(cargoFrom, cargoTo), 9, 0));
        UiNode inventory = Flex.col(2,
            Text.of(Component.translatable("screen.starhaven.ui.oxygen.inventory")).tone(Tone.DIM),
            SlotGrid.inventory(slots(cargoTo, cargoTo + 36)));
        boolean side = width - 2 * UiScreen.margin(width, height) - 16 >= 9 * 18 * 2 + 30;
        UiNode storage = side ? Flex.row(10, Spacer.fill(), cargo, inventory, Spacer.fill())
            : Flex.col(4, Flex.row(0, Spacer.fill(), cargo, Spacer.fill()), Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));
        Flex body = compact
            ? Flex.col(4, title, Flex.row(8, top.grow(1), info.grow(1)), new Seam(), storage)
            : Flex.col(5, title, top, info, new Seam(), storage);
        return new Frame(Frame.Style.PANEL, body);
    }
}

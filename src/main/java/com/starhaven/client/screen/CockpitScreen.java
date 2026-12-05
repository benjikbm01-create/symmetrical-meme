package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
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
import com.starhaven.network.ModNetwork;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Upgrade;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * The shuttle's cockpit (Stage 7): the ship from the side with its tank filled to the fuel level, the fuel gauge beside
 * the canister slot, hull, installed upgrades as icons (their effect on hover), Navigation (why it is unavailable when
 * it is), the cargo hold and the inventory. Same menu, slots and button as before.
 */
public class CockpitScreen extends UiMenuScreen<CockpitMenu> {

    private static final String K = "screen.starhaven.ui.cockpit.";

    public CockpitScreen(CockpitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private boolean seated() {
        Entity e = minecraft.level.getEntity(menu.shipId());
        return e != null && e.hasPassenger(minecraft.player);
    }

    private boolean canNavigate() {
        return seated() && menu.state() == SkylarkEntity.State.LANDED;
    }

    private int cargoSlots() {
        return menu.slots.size() - 1 - 36;
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = Parts.titleBar(this.title, null,
            new Chip(() -> Component.translatable(K + "state." + menu.state().name().toLowerCase(Locale.ROOT)),
                () -> menu.state() == SkylarkEntity.State.LANDED ? "check" : "ship",
                () -> menu.state() == SkylarkEntity.State.LANDED ? Tone.GOOD : Tone.ACCENT));

        int labelW = Parts.widest(ui, Component.translatable(K + "fuel"), Component.translatable(K + "hull"));
        UiNode fuel = Parts.gaugeRow("fuel", UiColors.ORANGE, Component.translatable(K + "fuel"), labelW,
            new Bar(() -> menu.fuel() / (double) menu.fuelCapacity(), () -> UiColors.ORANGE)
                .says(() -> Component.translatable("cockpit.starhaven.fuel", menu.fuel(), menu.fuelCapacity())),
            () -> Component.translatable(K + "amount", String.format("%,d", menu.fuel()), String.format("%,d", menu.fuelCapacity())), "99,999 / 99,999");
        UiNode hull = Parts.gaugeRow("hull", UiColors.TEAL, Component.translatable(K + "hull"), labelW,
            new Bar(() -> menu.condition() / 100.0, () -> menu.condition() < 40 ? UiColors.warn() : UiColors.good())
                .says(() -> Component.translatable("cockpit.starhaven.hull", menu.condition())),
            () -> Component.translatable(K + "percent", menu.condition()), "99,999 / 99,999");
        FlowRow upgrades = new FlowRow(3);
        boolean any = false;
        for (Upgrade u : Upgrade.values()) {
            if (!menu.hasUpgrade(u)) continue;
            any = true;
            upgrades.add(new ItemIcon(() -> new ItemStack(u.item())).tooltip(() -> Component.empty()
                .append(new ItemStack(u.item()).getHoverName()).append(": ").append(u.effect())));
        }
        UiNode upgradeRow = Flex.row(4, Icon.of("gear", UiColors.TEAL).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "upgrades")).tone(Tone.DIM).align(Flex.Align.CENTER),
            any ? upgrades.grow(1) : Text.of(Component.translatable("cockpit.starhaven.no_upgrades")).tone(Tone.DIM).grow(1).align(Flex.Align.CENTER));

        UiNode fuelSlot = Flex.col(2,
            Text.of(Component.translatable(K + "fuel_in")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(CockpitMenu.FUEL_SLOT), "drop", Component.translatable(K + "fuel_slot"))
                .ghost(i -> new ItemStack(com.starhaven.registry.ModItems.FUEL_CANISTER)).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "fuel_hint")).tone(Tone.ACCENT).center().lines(2).max(120, 9999));

        UiNode picture = new Paint(120, 50, (u, g, x, y, w, h, mx, my, pt) ->
            CraftPictures.ship(g, x, y, w, h, menu.fuel() / (double) menu.fuelCapacity(), menu.condition() / 100.0))
            .says(() -> Component.translatable("cockpit.starhaven.fuel", menu.fuel(), menu.fuelCapacity())).grow(1).max(9999, 70);

        UiNode nav = new UiButton(() -> Component.translatable("cockpit.starhaven.navigation"),
            () -> ClientPlayNetworking.send(new ModNetwork.OpenNavigation())).icon("route").enabledWhen(this::canNavigate)
            .tooltip(() -> canNavigate() ? null : Component.translatable(!seated() ? "cockpit.starhaven.sit_first" : "cockpit.starhaven.in_flight"))
            .id("nav");

        UiNode top = new Frame(Frame.Style.GRID, Flex.row(8, picture.align(Flex.Align.CENTER), fuelSlot.align(Flex.Align.CENTER))).pad(6, 4)
            .grow(compact ? 0 : 1).min(0, 56);
        UiNode gauges = Flex.col(3, fuel, hull, upgradeRow,
            Flex.row(6, Text.of(() -> seated() ? Component.translatable(K + "nav_ready") : Component.translatable("cockpit.starhaven.sit_first"))
                .wrap().tone(() -> seated() ? Tone.DIM : Tone.WARN).grow(1).align(Flex.Align.CENTER), nav.align(Flex.Align.CENTER)));

        Flex cargo = Flex.col(2,
            Text.of(() -> Component.translatable("cockpit.starhaven.cargo", menu.cargoSlots())).tone(Tone.DIM),
            new SlotGrid(slots(1, 1 + cargoSlots()), 9, 0));
        UiNode inventory = Flex.col(2,
            Text.of(Component.translatable("screen.starhaven.ui.oxygen.inventory")).tone(Tone.DIM),
            SlotGrid.inventory(slots(1 + cargoSlots(), 1 + cargoSlots() + 36)));
        UiNode storage = Flex.row(10, Spacer.fill(), cargo, inventory, Spacer.fill());
        if (!wide()) storage = Flex.col(4, Flex.row(0, Spacer.fill(), cargo, Spacer.fill()), Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));

        Flex body = compact
            ? Flex.col(4, title, Flex.row(8, top.grow(1), gauges.grow(1)), new Seam(), storage)
            : Flex.col(5, title, top, gauges, new Seam(), storage);
        return new Frame(Frame.Style.PANEL, body);
    }

    private boolean wide() {
        return width - 2 * com.starhaven.client.ui.UiScreen.margin(width, height) - 16 >= 9 * 18 * 2 + 30;
    }
}

package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiNode;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.RefineryMenu;
import com.starhaven.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Fuel Refinery on the Stage 7 machine template: coal, charcoal or lunar ice in → the refining column → Fuel Canisters
 * out, with the half-made canister's fuel as its own gauge. Same menu and data as before.
 */
public class RefineryScreen extends MachineScreen<RefineryMenu> {

    private static final MachineSpecs.Spec SPEC = new MachineSpecs.Spec("refinery", MachineSpecs.Picture.CHEMISTRY, 0, 1,
        List.of(new ItemStack(Items.COAL, 2), new ItemStack(Items.CHARCOAL, 2), new ItemStack(ModItems.LUNAR_ICE_CRYSTAL, 2)),
        List.of(new ItemStack(ModItems.FUEL_CANISTER)), List.of(), null);

    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SPEC);
    }

    @Override
    protected String key() {
        return "refinery";
    }

    @Override
    protected String status() {
        var v = FuelRefineryBlockEntity.Status.values();
        return v[Math.max(0, Math.min(v.length - 1, menu.data(2)))].name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected Component statusSentence() {
        return Component.translatable("status.starhaven.refinery." + status());
    }

    @Override
    protected double progress() {
        return menu.data(0) / (double) Math.max(1, menu.data(1));
    }

    @Override
    protected int gridGen() {
        return menu.data(4);
    }

    @Override
    protected int gridUse() {
        return menu.data(5);
    }

    @Override
    protected UiNode reading() {
        return Parts.gaugeRow("fuel", UiColors.ORANGE, Component.translatable(K + "refinery_buffer"),
            Parts.widest(ui, Component.translatable(K + "refinery_buffer")),
            new Bar(() -> menu.data(3) / (double) FuelRefineryBlockEntity.FUEL_PER_CANISTER, () -> 0xFFF2C53D)
                .says(() -> Component.translatable(K + "refinery_buffer_says", menu.data(3), FuelRefineryBlockEntity.FUEL_PER_CANISTER)),
            () -> Component.translatable("screen.starhaven.ui.oxygen.amount", menu.data(3), FuelRefineryBlockEntity.FUEL_PER_CANISTER), "99,999 / 99,999");
    }
}

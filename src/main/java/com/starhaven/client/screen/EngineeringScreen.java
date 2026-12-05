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
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiPanelScreen;
import com.starhaven.space.Panels;
import com.starhaven.space.Upgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * The vessel's engineering console (Stage 7): a systems diagram (fuel → generator → battery, water → life support →
 * air, the hull around them) lit by what is running, the gauges for fuel, battery, hull, air (with the time it lasts)
 * and water, installed upgrades as icons with their effect, and the three actions — auxiliary generator, load water,
 * repair — each saying why it is unavailable. Same panel data and actions as before.
 */
public class EngineeringScreen extends UiPanelScreen {

    private static final String K = "screen.starhaven.ui.engineering.";

    public EngineeringScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.engineering_console"), Panels.ENGINEERING, data);
    }

    private int i(String k) {
        return data.getInt(k);
    }

    private static String n(int v) {
        return String.format("%,d", v);
    }

    private boolean canGenerate() {
        return i("fuel") >= 50 && i("energy") < i("energyCapacity");
    }

    private boolean canWater() {
        return i("water") < i("waterCapacity");
    }

    private boolean canRepair() {
        return i("kits") > 0 && i("condition") < 100;
    }

    @Override
    protected UiNode build(Ui ui) {
        String where = data.getString("dock").isEmpty() ? Component.translatable("planet.starhaven." + data.getString("planet")).getString()
            : data.getString("dock");
        Component state = Component.translatable("engineering.starhaven.state." + data.getString("state").toLowerCase(Locale.ROOT));
        boolean ls = data.getBoolean("lifeSupport");
        UiNode title = Parts.titleBar(this.title, () -> Component.literal(data.getString("name")),
            new Chip(() -> Component.translatable(ls ? K + "life_on" : K + "life_off"), () -> "air", () -> ls ? Tone.GOOD : Tone.BAD));

        int labelW = Parts.widest(ui, Component.translatable(K + "fuel"), Component.translatable(K + "battery"), Component.translatable(K + "hull"),
            Component.translatable(K + "air"), Component.translatable(K + "water"));
        int fuel = i("fuel"), cap = Math.max(1, i("capacity")), e = i("energy"), ec = Math.max(1, i("energyCapacity")), c = i("condition");
        int o = i("oxygen"), oc = Math.max(1, i("oxygenCapacity")), w = i("water"), wc = Math.max(1, i("waterCapacity"));
        ScrollBox gauges = new ScrollBox(3,
            Text.of(Component.translatable("engineering.starhaven.where", where, state)).tone(Tone.DIM).wrap(),
            row("fuel", UiColors.ORANGE, K + "fuel", labelW, fuel / (double) cap, Component.translatable(K + "amount", n(fuel), n(cap))),
            row("battery", 0xFF5BC8F5, K + "battery", labelW, e / (double) ec, Component.translatable(K + "amount", n(e), n(ec))),
            row("hull", c < 40 ? UiColors.warn() : UiColors.good(), K + "hull", labelW, c / 100.0, Component.translatable(K + "percent", c)),
            row("o2", 0xFF8FE3FF, K + "air", labelW, o / (double) oc, Component.translatable(K + "air_value", n(o), com.starhaven.survival.Oxygen.time(o))),
            row("drop", UiColors.WATER, K + "water", labelW, w / (double) wc, Component.translatable(K + "amount", n(w), n(wc))),
            Flex.row(4, Icon.of(ls ? "check" : "cross", ls ? UiColors.good() : UiColors.bad()).align(Flex.Align.START),
                Text.of(Component.translatable(ls ? "engineering.starhaven.life_ok" : "engineering.starhaven.life_off")).wrap()
                    .tone(ls ? Tone.GOOD : Tone.BAD).grow(1)));
        gauges.id("gauges");

        UiNode diagram = new Frame(Frame.Style.GRID, new Paint(140, 70, this::paintSystems)
            .says(() -> Component.translatable(ls ? "engineering.starhaven.life_ok" : "engineering.starhaven.life_off")).grow(1)).pad(5).grow(2).min(100, 60);

        // upgrades
        FlowRow ups = new FlowRow(6);
        ListTag installed = data.getList("upgrades", Tag.TAG_STRING);
        for (int k = 0; k < installed.size(); k++) {
            String id = installed.getString(k);
            if (id.isEmpty()) {
                ups.add(Flex.row(3, Icon.of("plus", 0xFF92A9B8).align(Flex.Align.CENTER),
                    Text.of(Component.translatable("shipyard.starhaven.slot_empty")).tone(Tone.DIM)));
                continue;
            }
            Upgrade u = Upgrade.valueOf(id.toUpperCase(Locale.ROOT));
            ups.add(Flex.row(3, new ItemIcon(() -> new ItemStack(u.item())).tooltip(u::effect),
                Text.of(new ItemStack(u.item()).getHoverName()).tone(Tone.GOOD).max(150, 9999).align(Flex.Align.CENTER)));
        }
        UiNode upgrades = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            Text.of(Component.translatable("engineering.starhaven.upgrades")).tone(Tone.ACCENT),
            ups,
            Text.of(Component.translatable("engineering.starhaven.install_hint")).tone(Tone.DIM).wrap()));

        UiButton gen = new UiButton(() -> Component.translatable("engineering.starhaven.generator"), () -> act("generator", "")).icon("bolt")
            .enabledWhen(this::canGenerate).id("generator");
        gen.tooltip(() -> canGenerate() ? Component.translatable(K + "generator_tip")
            : Component.translatable(i("fuel") < 50 ? K + "why_low_fuel" : K + "why_battery_full"));
        UiButton water = new UiButton(() -> Component.translatable("engineering.starhaven.load_water"), () -> act("water", "")).kind(UiButton.Kind.LIGHT)
            .icon("drop").enabledWhen(this::canWater).id("water");
        water.tooltip(() -> canWater() ? null : Component.translatable(K + "why_water_full"));
        UiButton repair = new UiButton(() -> Component.translatable("engineering.starhaven.repair", i("kits")), () -> act("repair", ""))
            .kind(UiButton.Kind.LIGHT).icon("hull").enabledWhen(this::canRepair).id("repair");
        repair.tooltip(() -> canRepair() ? null : Component.translatable(i("kits") <= 0 ? K + "why_no_kits" : K + "why_hull_full"));
        FlowRow buttons = new FlowRow(4, gen, water, repair);

        boolean narrow = width < 420;
        UiNode main = narrow ? Flex.col(5, diagram, new Frame(Frame.Style.DISPLAY, gauges).grow(2))
            : Flex.row(5, diagram, new Frame(Frame.Style.DISPLAY, gauges).grow(3));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, main.grow(1), upgrades, buttons));
    }

    private UiNode row(String icon, int colour, String key, int labelW, double fill, Component value) {
        return Parts.gaugeRow(icon, colour, Component.translatable(key), labelW,
            new Bar(() -> fill, () -> colour).says(() -> Component.empty().append(Component.translatable(key)).append(": ").append(value)),
            () -> value, "99,999 / 99,999");
    }

    /** Fuel → generator → battery on top, water → life support → air below, inside the hull outline. */
    private void paintSystems(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int bw = Math.max(14, Math.min(64, (w - 20) / 4)), bh = Math.max(10, Math.min(36, (h - 16) / 3 - 12));
        int hullC = i("condition") < 40 ? UiColors.warn() : 0xFF5A6A78;
        g.fill(x + 2, y + 2, x + w - 2, y + 3, hullC);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, hullC);
        g.fill(x + 2, y + 2, x + 3, y + h - 2, hullC);
        g.fill(x + w - 3, y + 2, x + w - 2, y + h - 2, hullC);
        int y1 = y + h / 3 - bh / 2, y2 = y + 2 * h / 3 - bh / 2;
        int x1 = x + 8, x2 = x + w / 2 - bw / 2, x3 = x + w - 8 - bw;
        boolean gen = i("energy") < i("energyCapacity") && i("fuel") >= 50;
        boolean ls = data.getBoolean("lifeSupport");
        box(g, x1, y1, bw, bh, UiColors.ORANGE, i("fuel") / (double) Math.max(1, i("capacity")), "fuel");
        box(g, x2, y1, bw, bh, gen ? UiColors.ORANGE : 0xFF46505A, 0, "bolt");
        box(g, x3, y1, bw, bh, 0xFF5BC8F5, i("energy") / (double) Math.max(1, i("energyCapacity")), "battery");
        box(g, x1, y2, bw, bh, UiColors.WATER, i("water") / (double) Math.max(1, i("waterCapacity")), "drop");
        box(g, x2, y2, bw, bh, ls ? UiColors.good() : UiColors.bad(), 0, "air");
        box(g, x3, y2, bw, bh, 0xFF8FE3FF, i("oxygen") / (double) Math.max(1, i("oxygenCapacity")), "o2");
        String[] names = {K + "sys_fuel", K + "sys_generator", K + "sys_battery", K + "sys_water", K + "sys_life", K + "sys_air"};
        int[][] at = {{x1, y1}, {x2, y1}, {x3, y1}, {x1, y2}, {x2, y2}, {x3, y2}};
        int lw = Math.min(bw + 20, (w - 16) / 3);
        for (int k = 0; k < 6; k++) {
            ui.text(g, Component.translatable(names[k]), at[k][0] + bw / 2 - lw / 2, at[k][1] + bh + 2, lw, Ui.LINE,
                UiColors.Tone.NORMAL.on(UiColors.Surface.DARK), true, com.starhaven.client.ui.Text.HAlign.CENTER, mx, my);
        }
        link(g, x1 + bw, x2, y1 + bh / 2, true);
        link(g, x2 + bw, x3, y1 + bh / 2, gen);
        link(g, x1 + bw, x2, y2 + bh / 2, true);
        link(g, x2 + bw, x3, y2 + bh / 2, ls);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int colour, double fill, String icon) {
        g.fill(x, y, x + w, y + h, 0xFF3A4652);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0C1620);
        if (fill > 0) {
            int fh = (int) Math.round((h - 2) * Mth.clamp(fill, 0, 1));
            g.fill(x + 1, y + h - 1 - fh, x + w - 1, y + h - 1, UiColors.mix(colour, 0xFF000000, 0.35f));
        } else {
            g.fill(x + 1, y + 1, x + w - 1, y + 2, colour);
        }
        Ui.icon(g, icon, x + (w - 8) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private static void link(GuiGraphics g, int x0, int x1, int y, boolean on) {
        for (int x = x0 + 1; x < x1 - 1; x += 3) g.fill(x, y, x + 2, y + 1, on ? UiColors.CYAN : 0xFF2A3A4A);
    }
}

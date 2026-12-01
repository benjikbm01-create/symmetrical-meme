package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.space.Panels;
import com.starhaven.space.Upgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The vessel's engineering console: fuel, battery, hull and life support at a glance, installed upgrades, the
 * auxiliary generator (fuel → power, for when you cannot reach a dock) and minor repairs with a Repair Kit.
 */
public class EngineeringScreen extends PanelScreen {

    private static final int W = 300, H = 248;

    public EngineeringScreen(CompoundTag data) {
        super(Component.translatable("block.starhaven.engineering_console"), Panels.ENGINEERING, data, W, H);
    }

    @Override
    protected void init() {
        super.init();
        Button gen = addRenderableWidget(Button.builder(Component.translatable("engineering.starhaven.generator"), b -> act("generator", ""))
            .bounds(left + 8, top + H - 26, 110, 18).build());
        Button water = addRenderableWidget(Button.builder(Component.translatable("engineering.starhaven.load_water"), b -> act("water", ""))
            .bounds(left + 122, top + H - 26, 82, 18).build());
        water.active = data.getInt("water") < data.getInt("waterCapacity");
        gen.active = data.getInt("fuel") >= 50 && data.getInt("energy") < data.getInt("energyCapacity");
        Button repair = addRenderableWidget(Button.builder(Component.translatable("engineering.starhaven.repair", data.getInt("kits")), b -> act("repair", ""))
            .bounds(left + 208, top + H - 26, 84, 18).build());
        repair.active = data.getInt("kits") > 0 && data.getInt("condition") < 100;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left + 6, y = top + 22, dw = W - 12;
        UiTheme.display(g, x, y, dw, 118);
        g.drawString(font, data.getString("name"), x + 4, y + 4, UiTheme.CYAN, false);
        String where = data.getString("dock").isEmpty() ? Component.translatable("planet.starhaven." + data.getString("planet")).getString() : data.getString("dock");
        g.drawString(font, Component.translatable("engineering.starhaven.where", where,
            Component.translatable("engineering.starhaven.state." + data.getString("state").toLowerCase())), x + 4, y + 15, UiTheme.TEXT_DIM, false);
        int fuel = data.getInt("fuel"), cap = Math.max(1, data.getInt("capacity"));
        row(g, x + 4, y + 30, dw - 8, Component.translatable("dock.starhaven.ship_fuel", fuel, cap), fuel / (double) cap, UiTheme.ORANGE);
        int e = data.getInt("energy"), ec = Math.max(1, data.getInt("energyCapacity"));
        row(g, x + 4, y + 50, dw - 8, Component.translatable("dock.starhaven.ship_energy", String.format("%,d", e), String.format("%,d", ec)),
            e / (double) ec, 0xFF5BC8F5);
        int c = data.getInt("condition");
        row(g, x + 4, y + 70, dw - 8, Component.translatable("dock.starhaven.ship_hull", c), c / 100.0, c < 40 ? UiTheme.ORANGE : UiTheme.GO);
        int o = data.getInt("oxygen"), oc = Math.max(1, data.getInt("oxygenCapacity"));
        row(g, x + 4, y + 88, dw - 8, Component.translatable("engineering.starhaven.oxygen", String.format("%,d", o), String.format("%,d", oc),
            com.starhaven.survival.Oxygen.time(o), data.getInt("water"), data.getInt("waterCapacity")), o / (double) oc, 0xFF8FE3FF);
        boolean ls = data.getBoolean("lifeSupport");
        g.drawString(font, Component.translatable(ls ? "engineering.starhaven.life_ok" : "engineering.starhaven.life_off"), x + 4, y + 106,
            ls ? UiTheme.GO : UiTheme.NO_GO, false);
        // Upgrades
        int uy = y + 124;
        UiTheme.display(g, x, uy, dw, H - 30 - (uy - top));
        g.drawString(font, Component.translatable("engineering.starhaven.upgrades"), x + 4, uy + 4, UiTheme.CYAN, false);
        ListTag installed = data.getList("upgrades", Tag.TAG_STRING);
        for (int i = 0; i < installed.size(); i++) {
            String id = installed.getString(i);
            int rx = x + 4 + (i % 2) * 144, ry = uy + 16 + (i / 2) * 20;
            UiTheme.slot(g, rx, ry);
            if (!id.isEmpty()) {
                Upgrade u = Upgrade.valueOf(id.toUpperCase());
                g.renderItem(new ItemStack(u.item()), rx + 1, ry + 1);
                g.drawString(font, UiTheme.fit(font, u.effect().getString(), 118), rx + 21, ry + 5, UiTheme.GO, false);
            } else {
                g.drawString(font, Component.translatable("shipyard.starhaven.slot_empty"), rx + 21, ry + 5, UiTheme.TEXT_DIM, false);
            }
        }
        g.drawString(font, Component.translatable("engineering.starhaven.install_hint"), x + 4, uy + 58, UiTheme.TEXT_DIM, false);
    }

    private void row(GuiGraphics g, int x, int y, int w, Component label, double fill, int color) {
        g.drawString(font, label, x, y, UiTheme.TEXT, false);
        UiTheme.bar(g, x, y + 10, w, 5, fill, color);
    }
}

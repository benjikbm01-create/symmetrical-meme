package com.starboundfrontier.client;

import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Spacecraft assembly: typed bays, live engineering readout of the configuration, condition, repair and overhaul. */
public class ShipyardScreen extends AbstractContainerScreen<ShipyardMenu> {

    public ShipyardScreen(ShipyardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 212;
        imageHeight = 238;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.shipyard.repair"),
            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0)).bounds(leftPos + 146, topPos + 108, 60, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.starbound_frontier.shipyard.overhaul"),
            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1)).bounds(leftPos + 146, topPos + 126, 60, 16).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        HullType hull = menu.hull();
        UiTheme.panel(g, x, y, imageWidth, imageHeight);
        UiTheme.header(g, font, x + 1, y + 1, imageWidth - 2, Component.literal(menu.shipName()));
        Component mode = Component.translatable(menu.inOrbit() ? "screen.starbound_frontier.shipyard.orbital" : "screen.starbound_frontier.shipyard.ground");
        g.drawString(font, mode, x + imageWidth - 6 - font.width(mode), y + 3, menu.inOrbit() ? 0xFFC98BF2 : UiTheme.TEXT_DIM, false);

        UiTheme.inset(g, x + 6, y + 16, imageWidth - 12, 84);
        for (int i = 0; i < ShipyardMenu.SLOTS; i++) {
            Slot slot = menu.slots.get(i);
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            UiTheme.inset(g, sx, sy, 18, 18);
            if (!ShipyardRules.slotAvailable(hull, i)) {
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF1A1414);
                continue;
            }
            // Short bay label, drawn at 3/4 scale and centred over the slot.
            String cat = Component.translatable(hull.bays().get(i).translationKey() + ".short").getString();
            g.pose().pushPose();
            g.pose().translate(sx + 9 - font.width(cat) * 0.375f, sy - 7, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, cat, 0, 0, UiTheme.TEXT_MUTED, false);
            g.pose().popPose();
            int cond = menu.condition(i);
            if (slot.hasItem() || (i == 0 && hull.hasStockEngine())) {
                int color = cond >= 500 ? UiTheme.GO : cond >= 250 ? UiTheme.AMBER : UiTheme.NO_GO;
                g.fill(sx + 1, sy + 18, sx + 1 + 16 * cond / 1000, sy + 19, color);
            }
        }

        SpacecraftStats s = SpacecraftStats.compute(hull, menu.mirrorLoadout(), 0);
        int ty = y + 104;
        UiTheme.inset(g, x + 6, ty, 136, 50);
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.mass", String.format("%.1f", s.dryMass()), String.format("%.0f", hull.maxMass())), x + 10, ty + 3, s.dryMass() > hull.maxMass() ? UiTheme.NO_GO : UiTheme.TEXT, false);
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.tank", String.format("%,d", s.fuelCapacity()), String.format("%,d", menu.fuelMb())), x + 10, ty + 12, UiTheme.ACCENT, false);
        g.drawString(font, font.substrByWidth(Component.translatable("screen.starbound_frontier.shipyard.cargo_power", s.cargoSlots(), String.format("%,d", s.batteryCapacity())), 130).getString(), x + 10, ty + 21, UiTheme.TEXT_DIM, false);
        String eng = s.hasEngine() ? String.format("Vac x%.2f Atm x%.2f Lift %.0ft", s.vacuumEfficiency(), s.atmosphericEfficiency(), s.liftCapacity())
            : Component.translatable("nav.starbound_frontier.no_engine").getString();
        g.drawString(font, font.plainSubstrByWidth(eng, 130), x + 10, ty + 30, s.hasEngine() ? UiTheme.TEXT_DIM : UiTheme.NO_GO, false);
        g.drawString(font, font.plainSubstrByWidth(String.format("Heat %d  Rad %d  O2 %,d%s", s.heatProtection(), s.radiationProtection(),
            s.oxygenCapacity(), s.landingGear() ? "  Gear" : ""), 130), x + 10, ty + 39, UiTheme.TEXT_MUTED, false);

        double energy = menu.energy() / (double) ShipyardRules.CONSOLE_ENERGY_CAPACITY;
        UiTheme.gauge(g, x + 146, y + 146, 60, 5, energy, 0, 0, 0xFF3FA34D, 0);

        for (Slot slot : menu.slots) {
            if (slot.index < ShipyardMenu.SLOTS) continue;
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, UiTheme.BEZEL_DARK);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, UiTheme.INSET);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

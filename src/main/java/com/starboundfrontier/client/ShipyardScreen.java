package com.starboundfrontier.client;

import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.spacecraft.ComponentStats;
import com.starboundfrontier.spacecraft.HullClass;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Shipyard Console screen: component bays, live stat preview of the refit, and the console's energy reserve. */
public class ShipyardScreen extends AbstractContainerScreen<ShipyardMenu> {

    public ShipyardScreen(ShipyardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 204;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.panel(g, x, y, imageWidth, imageHeight);
        UiTheme.header(g, font, x + 1, y + 1, imageWidth - 2, title);
        Component mode = Component.translatable(menu.inOrbit() ? "screen.starbound_frontier.shipyard.orbital" : "screen.starbound_frontier.shipyard.ground");
        g.drawString(font, mode, x + imageWidth - 6 - font.width(mode), y + 3, menu.inOrbit() ? 0xFFC98BF2 : UiTheme.TEXT_DIM, false);

        // Component bays
        UiTheme.inset(g, x + 6, y + 18, imageWidth - 12, 46);
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.engine"), x + 12, y + 22, UiTheme.TEXT_DIM, false);
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.modules"), x + 62, y + 22, UiTheme.TEXT_DIM, false);
        g.fill(x + 51, y + 34, x + 52, y + 62, UiTheme.BEZEL_DARK);
        for (int i = 0; i < ShipyardMenu.SLOTS; i++) {
            Slot slot = menu.slots.get(i);
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            boolean available = ShipyardRules.slotAvailable(i, menu.tier());
            UiTheme.inset(g, sx, sy, 18, 18);
            if (!available) {
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF1A1414);
                for (int d = 2; d < 16; d += 3) g.fill(sx + d, sy + 16 - d, sx + d + 1, sy + 17 - d, 0xFF3A2626);
            } else if (!slot.hasItem()) {
                g.fill(sx + 6, sy + 8, sx + 12, sy + 10, 0x335B7388);
                g.fill(sx + 8, sy + 6, sx + 10, sy + 12, 0x335B7388);
            }
        }

        // Stats preview
        SpacecraftStats stats = SpacecraftStats.compute(menu.tier(), menu.mirrorLoadout(), 0);
        HullClass hull = stats.hull();
        int ty = y + 66;
        UiTheme.inset(g, x + 6, ty, imageWidth - 12, 33);
        ComponentStats eng = stats.engine();
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.hull", hull.tier(), String.format("%.1f", stats.dryMass())), x + 10, ty + 4, UiTheme.TEXT, false);
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.tank", String.format("%,d", stats.fuelCapacity()), String.format("%,d", menu.fuelMb())), x + 10, ty + 13, UiTheme.ACCENT, false);
        String eff = String.format("Vac x%.2f  Atm x%.2f", eng.vacuumEfficiency(), eng.atmosphericEfficiency())
            + (eng.ascentMultiplier() != 1 ? String.format("  Lift %+d%%", Math.round((1 - eng.ascentMultiplier()) * 100)) : "");
        g.drawString(font, eff, x + 10, ty + 22, UiTheme.TEXT_DIM, false);

        // Energy reserve
        double energy = menu.energy() / (double) ShipyardRules.CONSOLE_ENERGY_CAPACITY;
        UiTheme.gauge(g, x + 6, y + 112, imageWidth - 12, 6, energy, 0, 0, 0xFF3FA34D, 0);
        String e = String.format("%,d / %,d", menu.energy(), ShipyardRules.CONSOLE_ENERGY_CAPACITY);
        g.drawString(font, e, x + imageWidth - 6 - font.width(e), y + 102, UiTheme.TEXT_MUTED, false);

        // Player inventory wells
        for (Slot slot : menu.slots) {
            if (slot.index < ShipyardMenu.SLOTS) continue;
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, UiTheme.BEZEL_DARK);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, UiTheme.INSET);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("screen.starbound_frontier.shipyard.energy"), 8, 102, UiTheme.TEXT_MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

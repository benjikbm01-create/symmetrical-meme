package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.network.ModNetwork;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Upgrade;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The shuttle's cockpit: fuel (pour canisters into the slot), hull integrity, installed upgrades, the Navigation
 * button (choose a destination and launch there) and the cargo hold.
 */
public class CockpitScreen extends AbstractContainerScreen<CockpitMenu> {

    private Button navigation;

    public CockpitScreen(CockpitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 296;
    }

    private boolean seated() {
        Entity e = minecraft.level.getEntity(menu.shipId());
        return e != null && e.hasPassenger(minecraft.player);
    }

    @Override
    protected void init() {
        super.init();
        navigation = addRenderableWidget(Button.builder(Component.translatable("cockpit.starhaven.navigation"),
            b -> ClientPlayNetworking.send(new ModNetwork.OpenNavigation())).bounds(leftPos + 8, topPos + 92, 160, 20).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        navigation.active = seated() && menu.state() == SkylarkEntity.State.LANDED;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth, title);
        for (Slot s : menu.slots) if (s.isActive()) UiTheme.slot(g, x + s.x, y + s.y);
        int fuel = menu.fuel(), cap = menu.fuelCapacity();
        g.drawString(font, Component.translatable("cockpit.starhaven.fuel", fuel, cap), x + 8, y + 21, UiTheme.TEXT_DARK, false);
        UiTheme.bar(g, x + 8, y + 31, 138, 8, fuel / (double) cap, UiTheme.ORANGE);
        g.drawString(font, Component.translatable("cockpit.starhaven.fuel_slot"), x + 8, y + 42, UiTheme.FRAME_DARK, false);
        // Status display
        UiTheme.display(g, x + 6, y + 52, imageWidth - 12, 36);
        int c = menu.condition();
        g.drawString(font, Component.translatable("cockpit.starhaven.hull", c), x + 11, y + 56, c < 40 ? UiTheme.ORANGE : UiTheme.TEXT, false);
        UiTheme.bar(g, x + 90, y + 57, 74, 6, c / 100.0, c < 40 ? UiTheme.ORANGE : UiTheme.GO);
        int ux = x + 11;
        boolean any = false;
        for (Upgrade u : Upgrade.values()) {
            if (!menu.hasUpgrade(u)) continue;
            g.renderItem(new ItemStack(u.item()), ux, y + 68);
            ux += 18;
            any = true;
        }
        if (!any) g.drawString(font, Component.translatable("cockpit.starhaven.no_upgrades"), x + 11, y + 72, UiTheme.TEXT_DIM, false);
        if (!seated()) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("cockpit.starhaven.sit_first").getString(), imageWidth - 16),
                x + 8, y + 116, UiTheme.ORANGE, false);
        } else {
            g.drawString(font, Component.translatable("cockpit.starhaven.cargo", menu.cargoSlots()), x + 8, y + 117, UiTheme.TEXT_DARK, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int ux = leftPos + 11;
        for (Upgrade u : Upgrade.values()) {
            if (!menu.hasUpgrade(u)) continue;
            if (mouseX >= ux && mouseX < ux + 16 && mouseY >= topPos + 68 && mouseY < topPos + 84) g.renderTooltip(font, u.effect(), mouseX, mouseY);
            ux += 18;
        }
        if (navigation.isHovered() && !navigation.active) {
            Component why = !seated() ? Component.translatable("cockpit.starhaven.sit_first") : Component.translatable("cockpit.starhaven.in_flight");
            g.renderTooltip(font, why, mouseX, mouseY);
        }
        renderTooltip(g, mouseX, mouseY);
    }
}

package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.network.ModNetwork;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * The cockpit: where you are, every destination with its fuel cost, what is left after arrival and whether you can
 * get back, a Launch button that tells you what is missing, the fuel slot and the cargo hold.
 */
public class CockpitScreen extends AbstractContainerScreen<CockpitMenu> {

    private Button launch;
    private Planet target;

    public CockpitScreen(CockpitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 262;
    }

    private Planet here() {
        return Planets.of(minecraft.level.dimension()).orElse(Planets.EARTH);
    }

    private List<Planet> destinations() {
        return Planets.ALL.stream().filter(p -> Planets.fuelCost(here(), p) > 0).toList();
    }

    private boolean seated() {
        Entity e = minecraft.level.getEntity(menu.shipId());
        return e != null && e.hasPassenger(minecraft.player);
    }

    @Override
    protected void init() {
        super.init();
        target = destinations().isEmpty() ? null : destinations().getFirst();
        launch = addRenderableWidget(Button.builder(Component.translatable("cockpit.starhaven.launch"), b -> {
            if (target != null) ClientPlayNetworking.send(new ModNetwork.Launch(menu.shipId(), target.id()));
        }).bounds(leftPos + 104, topPos + 55, 64, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        launch.active = target != null && seated() && menu.state() == SkylarkEntity.State.LANDED
            && menu.fuel() >= Planets.fuelCost(here(), target);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth, title);
        for (Slot s : menu.slots) UiTheme.slot(g, x + s.x, y + s.y);
        // Fuel
        int fuel = menu.fuel();
        g.drawString(font, Component.translatable("cockpit.starhaven.fuel", fuel, SkylarkEntity.FUEL_CAPACITY), x + 8, y + 21, UiTheme.TEXT_DARK, false);
        UiTheme.bar(g, x + 8, y + 31, 138, 8, fuel / (double) SkylarkEntity.FUEL_CAPACITY, 0xFFF2922E);
        g.drawString(font, Component.translatable("cockpit.starhaven.fuel_slot"), x + 8, y + 42, UiTheme.FRAME_DARK, false);
        // Navigation
        UiTheme.display(g, x + 6, y + 52, imageWidth - 12, 62);
        Planet here = here();
        g.drawString(font, UiTheme.fit(font, Component.translatable("cockpit.starhaven.location", here.displayName()).getString(), 90), x + 11, y + 56, UiTheme.TEXT_DIM, false);
        if (target == null) {
            g.drawString(font, Component.translatable("cockpit.starhaven.no_destinations"), x + 11, y + 70, UiTheme.ORANGE, false);
        } else {
            int cost = Planets.fuelCost(here, target);
            int after = fuel - cost;
            int back = Planets.fuelCost(target, here);
            g.fill(x + 11, y + 68, x + 15, y + 72, 0xFF000000 | target.colour());
            g.drawString(font, target.displayName(), x + 19, y + 66, UiTheme.CYAN, false);
            g.drawString(font, Component.translatable("cockpit.starhaven.cost", cost), x + 11, y + 78, after >= 0 ? UiTheme.TEXT : UiTheme.NO_GO, false);
            if (after < 0) {
                g.drawString(font, Component.translatable("cockpit.starhaven.short", -after), x + 11, y + 89, UiTheme.NO_GO, false);
            } else {
                g.drawString(font, Component.translatable("cockpit.starhaven.after", after), x + 11, y + 89, UiTheme.TEXT_DIM, false);
                boolean canReturn = after >= back;
                if (seated()) {
                    g.drawString(font, UiTheme.fit(font, Component.translatable(canReturn ? "cockpit.starhaven.return_ok" : "cockpit.starhaven.return_no", back).getString(), imageWidth - 22),
                        x + 11, y + 100, canReturn ? UiTheme.GO : UiTheme.ORANGE, false);
                }
            }
            if (!seated()) {
                // Loading cargo from outside (sneak-click): say why Launch is greyed out, inside the display.
                g.drawString(font, UiTheme.fit(font, Component.translatable("cockpit.starhaven.sit_first").getString(), imageWidth - 22),
                    x + 11, y + 100, UiTheme.ORANGE, false);
            }
        }
        g.drawString(font, Component.translatable("cockpit.starhaven.cargo"), x + 8, y + 118, UiTheme.TEXT_DARK, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (launch.isHovered() && !launch.active && target != null) {
            Component why;
            if (!seated()) why = Component.translatable("cockpit.starhaven.sit_first");
            else if (menu.state() != SkylarkEntity.State.LANDED) why = Component.translatable("cockpit.starhaven.in_flight");
            else why = Component.translatable("cockpit.starhaven.need_fuel", Planets.fuelCost(here(), target) - menu.fuel());
            g.renderTooltip(font, why, mouseX, mouseY);
        }
        renderTooltip(g, mouseX, mouseY);
    }
}

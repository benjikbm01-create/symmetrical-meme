package com.starhaven.client.stage3;

import com.starhaven.client.UiTheme;
import com.starhaven.vehicle.VehicleMenu;
import com.starhaven.vehicle.VehicleUpgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Rover / exosuit screen: battery and charging, headlights, recover, cargo, upgrades (garage), pack for transport. */
public class VehicleScreen extends AbstractContainerScreen<VehicleMenu> {

    private Button lights, recover, pack;

    public VehicleScreen(VehicleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 254;
        inventoryLabelY = VehicleMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        lights = addRenderableWidget(Button.builder(Component.translatable("vehicle.starhaven.lights"), b -> click(VehicleMenu.BUTTON_LIGHTS))
            .bounds(leftPos + 8, topPos + 56, 52, 16).build());
        recover = addRenderableWidget(Button.builder(Component.translatable("vehicle.starhaven.recover"), b -> click(VehicleMenu.BUTTON_RECOVER))
            .bounds(leftPos + 62, topPos + 56, 52, 16).build());
        recover.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("vehicle.starhaven.recover_help")));
        pack = addRenderableWidget(Button.builder(Component.translatable("vehicle.starhaven.pack"), b -> click(VehicleMenu.BUTTON_PACK))
            .bounds(leftPos + 116, topPos + 56, 52, 16).build());
    }

    private void click(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean garage = menu.garage();
        pack.active = (menu.flags() & VehicleMenu.FLAG_PACKABLE) != 0;
        pack.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(
            !garage ? "vehicle.starhaven.pack_garage" : pack.active ? "vehicle.starhaven.pack_help" : "vehicle.starhaven.pack_research")));
        lights.visible = menu.kind() == 0 || menu.kind() == 2;
        lights.setMessage(Component.translatable((menu.flags() & VehicleMenu.FLAG_LIGHTS) != 0 ? "vehicle.starhaven.lights_on" : "vehicle.starhaven.lights_off"));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth, title);
        // status
        UiTheme.display(g, x + 6, y + 18, imageWidth - 12, 36);
        int e = menu.energy(), cap = menu.capacity();
        g.drawString(font, Component.translatable("vehicle.starhaven.battery", String.format("%,d", e), String.format("%,d", cap)), x + 10, y + 22, UiTheme.TEXT, false);
        UiTheme.bar(g, x + 10, y + 33, imageWidth - 20, 6, e / (double) cap, e < cap / 10 ? UiTheme.NO_GO : 0xFF5BC8F5);
        int flags = menu.flags();
        Component state = (flags & VehicleMenu.FLAG_CHARGING) != 0 ? Component.translatable("vehicle.starhaven.charging")
            : e == 0 ? Component.translatable("vehicle.starhaven.flat") : Component.translatable("vehicle.starhaven.not_charging");
        g.drawString(font, state, x + 10, y + 43, (flags & VehicleMenu.FLAG_CHARGING) != 0 ? UiTheme.GO : e == 0 ? UiTheme.NO_GO : UiTheme.TEXT_DIM, false);
        Component air = Component.translatable((flags & VehicleMenu.FLAG_AIR) != 0 ? "vehicle.starhaven.air_ok" : "vehicle.starhaven.air_off");
        g.drawString(font, air, x + imageWidth - 10 - font.width(air), y + 43, (flags & VehicleMenu.FLAG_AIR) != 0 ? UiTheme.GO : UiTheme.NO_GO, false);
        // upgrades
        String upLabel = Component.translatable(menu.garage() ? "vehicle.starhaven.upgrades" : "vehicle.starhaven.upgrades_garage").getString();
        g.drawString(font, UiTheme.fit(font, upLabel, VehicleMenu.UPGRADE_X - 12), x + 8, y + VehicleMenu.UPGRADE_Y - 2, UiTheme.TEXT_DARK, false);
        for (Slot s : menu.slots) {
            if (!s.isActive()) continue;
            UiTheme.slot(g, x + s.x, y + s.y);
        }
        // the first installed upgrade's effect is spelled out under the slots (each upgrade's tooltip has the rest)
        for (int i = 0; i < 3; i++) {
            VehicleUpgrade u = VehicleUpgrade.of(menu.slots.get(i).getItem());
            if (u == null) continue;
            g.drawString(font, UiTheme.fit(font, u.effect().getString(), 112), x + 8, y + VehicleMenu.UPGRADE_Y + 8, UiTheme.TEXT_DIM, false);
            break;
        }
        g.drawString(font, Component.translatable("vehicle.starhaven.cargo", menu.cargoSlots()), x + 8, y + VehicleMenu.CARGO_Y - 10, UiTheme.TEXT_DARK, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, UiTheme.TEXT_DARK, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}

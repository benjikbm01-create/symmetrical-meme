package com.starboundfrontier.ship;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Opens ship menus for a record. */
public final class ShipMenus {

    private ShipMenus() {}

    public static void openHatch(ServerPlayer player, SpacecraftRecord record) {
        player.openMenu(new ExtendedScreenHandlerFactory<ShipPanelMenu.OpenData>() {
            @Override
            public ShipPanelMenu.OpenData getScreenOpeningData(ServerPlayer p) {
                return new ShipPanelMenu.OpenData(record.id(), record.name(), record.hull().id(), record.stats().cargoSlots());
            }

            @Override
            public Component getDisplayName() {
                return record.displayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return ShipPanelMenu.server(id, inventory, record);
            }
        });
    }
}

package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.menu.ShipyardMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

public final class SBMenus {

    public static final MenuType<ShipyardMenu> SHIPYARD = Registry.register(BuiltInRegistries.MENU,
        StarboundFrontier.id("shipyard"), new ExtendedScreenHandlerType<>(ShipyardMenu::new, ShipyardMenu.OpenData.STREAM_CODEC));

    public static final MenuType<com.starboundfrontier.ship.ShipPanelMenu> SHIP_PANEL = Registry.register(BuiltInRegistries.MENU,
        StarboundFrontier.id("ship_panel"), new ExtendedScreenHandlerType<>(com.starboundfrontier.ship.ShipPanelMenu::new,
            com.starboundfrontier.ship.ShipPanelMenu.OpenData.STREAM_CODEC));

    private SBMenus() {}

    public static void init() {}
}

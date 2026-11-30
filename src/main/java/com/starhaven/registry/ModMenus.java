package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.machine.OxygenGeneratorMenu;
import com.starhaven.machine.RefineryMenu;
import com.starhaven.ship.CockpitMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {

    public static final MenuType<RefineryMenu> REFINERY = register("fuel_refinery", new MenuType<>(RefineryMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<OxygenGeneratorMenu> OXYGEN_GENERATOR = register("oxygen_generator", new MenuType<>(OxygenGeneratorMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<CockpitMenu> COCKPIT = register("cockpit", new MenuType<>(CockpitMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {}

    private static <T extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<T> register(String name, MenuType<T> type) {
        return Registry.register(BuiltInRegistries.MENU, Starhaven.id(name), type);
    }

    public static void init() {}
}

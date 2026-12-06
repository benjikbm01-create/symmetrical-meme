package com.starhaven.client.compat;

import com.starhaven.client.settings.SettingsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu integration (optional): Mod Menu's "Configure" button opens the Starhaven settings screen. Mod Menu is a
 * compile-only dependency; Fabric only loads this class through the {@code modmenu} entrypoint, i.e. when Mod Menu is
 * installed, so the game runs the same without it.
 */
public class ModMenuEntry implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SettingsScreen::new;
    }
}

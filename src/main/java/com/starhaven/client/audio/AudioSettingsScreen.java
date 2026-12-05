package com.starhaven.client.audio;

import com.starhaven.client.settings.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/**
 * Starhaven audio settings. Stage 7: absorbed into the one Starhaven settings screen; this opens it on its Audio tab
 * (the same volumes, vacuum filter and music options, saved on close as before).
 */
public class AudioSettingsScreen extends SettingsScreen {

    public AudioSettingsScreen(@Nullable Screen parent) {
        super(parent, Tab.AUDIO);
    }
}

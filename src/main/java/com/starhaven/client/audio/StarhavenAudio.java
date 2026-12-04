package com.starhaven.client.audio;

import com.starhaven.client.screen.PdaScreen;
import com.starhaven.registry.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/**
 * Client audio entry point (registered from {@code StarhavenClient}): one tick in a fixed order (mixer, oxygen cues,
 * craft, ambience, music), clean stops on dimension change, death and leaving the world, the PDA's
 * "Audio" button and the navigation computer's beeps. Everything here is client-only; common code never sees it.
 */
public final class StarhavenAudio {

    private static ClientLevel lastLevel;
    private static boolean wasDead;
    /** Ticks after a world change during which the synced air state may still describe the old world. */
    private static int settle;

    private StarhavenAudio() {}

    /** True for a moment after a world change, until the server has described the new surroundings. */
    public static boolean settling() {
        return settle > 0;
    }

    public static void init() {
        AudioSettings.load();
        ClientTickEvents.END_CLIENT_TICK.register(StarhavenAudio::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            AudioLog.log("left the world: all Starhaven sounds stopped");
            stopWorldSounds();
            MusicDirector.reset();
            DriveSounds.reset();
            AudioMixer.reset();
            lastLevel = null;
        }));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof PdaScreen) {
                // the PDA frame is 340 x 210, centred; the button sits at the right end of its title bar
                int left = (w - 340) / 2, top = (h - 210) / 2;
                Screens.getButtons(screen).add(new AudioSettingsScreen.ThemedButton(left + 340 - 66 - 52, top + 4, 46, 12,
                    Component.translatable("screen.starhaven.audio"), () -> client.setScreen(new AudioSettingsScreen(screen))));
            }
            String n = screen.getClass().getSimpleName();
            if (n.equals("NavigationScreen") || n.equals("CockpitScreen")) {
                Sfx.play(Sfx.head(AudioHooks.aboardOdyssey() ? ModSounds.ODYSSEY_NAV_BEEP : ModSounds.SHIP_NAV_BEEP,
                    SoundSource.NEUTRAL, 0.5f, 1f));
            }
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.level != lastLevel) {
            if (lastLevel != null || mc.level != null) {
                AudioLog.log("level change {} -> {}: world sounds stopped", Places.id(lastLevel), Places.id(mc.level));
            }
            stopWorldSounds();
            lastLevel = mc.level;
            settle = 30;                     // the server's Environment update comes once a second
        }
        if (settle > 0) settle--;
        AudioMixer.tick(mc);
        if (mc.player == null || mc.level == null) return;
        boolean dead = !mc.player.isAlive();
        if (dead != wasDead) {
            AudioLog.log(dead ? "death: world sounds stopped" : "respawned");
            if (dead) {
                stopWorldSounds();
                DriveSounds.stop();
            }
            wasDead = dead;
        }
        if (!dead) {
            if (settle == 0) {
                OxygenCues.tick(mc);
                Ambience.tick(mc);
                OdysseyAcoustics.tick(mc);
            }
            VehicleSounds.tick(mc);
            DriveSounds.tick(mc);
        }
        MusicDirector.tick(mc);
    }

    /**
     * Oxygen loops, craft and ambience stop at once (music has its own rules). Stage 7: so do any breathing sounds an
     * older version may have left playing (breathing was removed; see {@link RetiredSounds}).
     */
    public static void stopWorldSounds() {
        RetiredSounds.stopAll();
        OxygenCues.stopAll();
        VehicleSounds.stopAll();
        Ambience.stopAll();
        OdysseyAcoustics.stopAll();
    }
}

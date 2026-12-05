package com.starhaven.client.audio;

import com.mojang.blaze3d.audio.Channel;
import com.starhaven.Starhaven;
import com.starhaven.client.ClientState;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.mixin.client.ChannelAccessor;
import com.starhaven.mixin.client.SoundEngineAccessor;
import com.starhaven.mixin.client.SoundManagerAccessor;
import com.starhaven.survival.Breathing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALCapabilities;
import org.lwjgl.openal.EXTEfx;

import java.util.Map;

/**
 * The client mixer behind {@code SoundEngineMixin}.
 * <ul>
 *   <li>Group volumes: each Starhaven sound is multiplied by its group's volume ({@link AudioSettings}).</li>
 *   <li>Vacuum filter: where there is no air (an airless world, outside a habitat or craft), sounds from the world are
 *   muffled: quieter and, where OpenAL EFX is available, low-passed. The suit, warnings, music, UI and
 *   "contact" sounds (within 1.6 blocks, or from the craft you sit in) stay clear. Inside a habitat or a craft on an
 *   airless world, only sounds from outside it are muffled. Two levels (all / outside-only) glide over ~0.8 s, so
 *   walking through an airlock or climbing into a cockpit crossfades.</li>
 *   <li>Warning repeats are rate-limited (low oxygen 8 s, critical 2.5 s) and the server's periodic engine roar is
 *   dropped while the client plays a continuous thrust loop for that ship.</li>
 * </ul>
 */
public final class AudioMixer {

    private static final ResourceLocation OXYGEN_LOW = Starhaven.id("oxygen_low");
    private static final ResourceLocation OXYGEN_CRITICAL = Starhaven.id("oxygen_critical");
    private static final ResourceLocation ENGINE_ROAR = Starhaven.id("engine_roar");
    private static final ResourceLocation DISCOVERY = Starhaven.id("discovery");
    private static final float CONTACT = 1.6f;

    /** Muffling of every world sound (listener outside in vacuum), and of sounds outside the enclosure you are in. */
    private static float levelAll, levelOutside;
    private static float lastAppliedAll = -1, lastAppliedOutside = -1;
    private static int enclosure;                     // 0 none, 1 habitat/shelter, 2 craft
    private static double lx, ly, lz;
    private static Entity craft;
    private static long lastLow, lastCritical;
    private static int ticks;

    private AudioMixer() {}

    // ------------------------------------------------------------------ per tick

    public static void tick(Minecraft mc) {
        ticks++;
        LocalPlayer p = mc.player;
        float targetAll = 0, targetOutside = 0;
        enclosure = 0;
        craft = null;
        if (p != null && mc.level != null) {
            var eye = p.getEyePosition();
            lx = eye.x;
            ly = eye.y;
            lz = eye.z;
            float strength = AudioSettings.vacuumFilter();
            if (Places.airless(Places.id(mc.level)) && !p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && !p.isSpectator()) {
                switch (ClientState.air) {
                    case VACUUM -> targetAll = strength;
                    case HABITAT, SHELTER -> {
                        enclosure = 1;
                        targetOutside = strength;
                    }
                    case COCKPIT, VEHICLE -> {
                        enclosure = 2;
                        craft = p.getVehicle();
                        targetOutside = strength;
                    }
                    default -> { }
                }
            }
            craft = craft == null ? p.getVehicle() : craft;
        }
        float step = 1f / 16f;
        float oldAll = levelAll, oldOut = levelOutside;
        levelAll += clamp(targetAll - levelAll, step);
        levelOutside += clamp(targetOutside - levelOutside, step);
        if ((oldAll < 0.01f) != (levelAll < 0.01f) || (oldOut < 0.01f) != (levelOutside < 0.01f)) {
            AudioLog.log("vacuum filter: all {} outside {} (enclosure {})", String.format("%.2f", levelAll),
                String.format("%.2f", levelOutside), enclosure);
        }
        boolean moving = Math.abs(levelAll - lastAppliedAll) > 0.02f || Math.abs(levelOutside - lastAppliedOutside) > 0.02f;
        boolean refresh = (levelAll > 0.01f || levelOutside > 0.01f) && ticks % 20 == 0;
        if (moving || refresh || (ticks % 20 == 0 && lastAppliedAll != levelAll)) apply(mc);
    }

    private static float clamp(float d, float step) {
        return Math.max(-step, Math.min(step, d));
    }

    /** Re-applies volume and low-pass to sounds that are already playing (only while the filter moves, and twice a
     * second while it is on, so new sounds and moving sources stay right). */
    private static void apply(Minecraft mc) {
        lastAppliedAll = levelAll;
        lastAppliedOutside = levelOutside;
        SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).starhaven$engine();
        SoundEngineAccessor acc = (SoundEngineAccessor) engine;
        if (!acc.starhaven$loaded()) return;
        for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> e : acc.starhaven$channels().entrySet()) {
            SoundInstance s = e.getKey();
            float hf = highs(s);
            boolean tickable = s instanceof TickableSoundInstance;   // their volume is recomputed every tick anyway
            float vol = tickable ? -1f : acc.starhaven$volume(s);
            e.getValue().execute(ch -> {
                if (vol >= 0) ch.setVolume(vol);
                Efx.apply(ch, hf);
            });
        }
    }

    /** Called right after a sound started: give it the low-pass at once. */
    public static void started(SoundEngine engine, SoundInstance s) {
        if (levelAll < 0.01f && levelOutside < 0.01f) return;
        ChannelAccess.ChannelHandle h = ((SoundEngineAccessor) engine).starhaven$channels().get(s);
        if (h == null) return;
        float hf = highs(s);
        if (hf < 0.999f) h.execute(ch -> Efx.apply(ch, hf));
    }

    // ------------------------------------------------------------------ per sound

    /** How muffled this sound is now, 0..1. */
    static float muffle(SoundInstance s) {
        if (levelAll < 0.001f && levelOutside < 0.001f) return 0f;
        if (SoundGroups.protectedFromVacuum(s)) return 0f;
        double dx = s.getX() - lx, dy = s.getY() - ly, dz = s.getZ() - lz;
        if (dx * dx + dy * dy + dz * dz < CONTACT * CONTACT) return 0f;                // you touch it: you hear it
        if (craft != null && craft.getBoundingBox().inflate(1.0).contains(s.getX(), s.getY(), s.getZ())) return 0f;
        float m = levelAll;
        if (levelOutside > 0.001f && outsideEnclosure(s)) m = Math.max(m, levelOutside);
        return m;
    }

    private static boolean outsideEnclosure(SoundInstance s) {
        if (enclosure == 2) return true;                                              // the craft test is above
        for (HabitatModule m : ClientState.habitats) {
            AABB box = m.box();
            if (box.inflate(0.5).contains(s.getX(), s.getY(), s.getZ())) return false;
        }
        if (ClientState.air == Breathing.Air.SHELTER) {
            double dx = s.getX() - lx, dz = s.getZ() - lz;
            return dx * dx + dz * dz > 9;
        }
        return true;
    }

    private static float highs(SoundInstance s) {
        return 1f - 0.92f * muffle(s);
    }

    /** Volume multiplier for a sound: its group volume times the vacuum muffling. */
    public static float factor(SoundInstance s) {
        float f = 1f;
        AudioSettings.Group g = SoundGroups.of(s.getLocation());
        if (g != null) f *= AudioSettings.volume(g);
        float m = muffle(s);
        if (m > 0) f *= 1f - (Efx.available() ? 0.6f : 0.8f) * m;
        return f;
    }

    /** True to drop the sound before it starts. */
    public static boolean veto(SoundInstance s) {
        ResourceLocation id = s.getLocation();
        if (!"starhaven".equals(id.getNamespace())) return false;
        // Stage 7: helmet breathing was removed (player request). The ids stay registered (permanent), but nothing may
        // play them: not an old client loop, not a server, a command or a datapack.
        if (RetiredSounds.retired(id)) return log(s, "vetoed: breathing sounds were removed");
        long now = System.currentTimeMillis();
        if (id.equals(OXYGEN_LOW)) {
            if (now - lastLow < 8000) return log(s, "vetoed: low-oxygen repeat");
            lastLow = now;
        } else if (id.equals(OXYGEN_CRITICAL)) {
            if (now - lastCritical < 2500) return log(s, "vetoed: critical repeat");
            lastCritical = now;
        } else if (id.equals(ENGINE_ROAR) && !(s instanceof TickableSoundInstance)
            && VehicleSounds.thrustLoopNear(s.getX(), s.getY(), s.getZ())) {
            return log(s, "vetoed: the client's thrust loop covers it");
        } else if (id.equals(DISCOVERY)) {
            MusicDirector.onDiscovery();
        }
        if (AudioLog.ON) {
            AudioLog.log("sound {}{} (muffled {})", id, s instanceof TickableSoundInstance ? " [loop]" : "",
                String.format("%.2f", muffle(s)));
        }
        return false;
    }

    private static boolean log(SoundInstance s, String why) {
        AudioLog.log("{} {}", s.getLocation(), why);
        return true;
    }

    /** Reset on leaving a world. */
    public static void reset() {
        levelAll = levelOutside = 0;
        lastAppliedAll = lastAppliedOutside = -1;
        craft = null;
    }

    /** OpenAL EFX low-pass on a channel's direct path; probed once on the sound thread, off for good if missing. */
    static final class Efx {
        private static volatile int state;            // 0 unknown, 1 available, -1 unavailable
        private static int filter;

        static boolean available() {
            return state > 0;
        }

        static void apply(Channel ch, float gainHF) {
            if (state < 0) return;
            try {
                if (state == 0) {
                    if (gainHF >= 0.999f) return;
                    ALCapabilities caps = AL.getCapabilities();
                    if (caps.alGenFilters == 0 || caps.alFilteri == 0 || caps.alFilterf == 0) {
                        state = -1;
                        Starhaven.LOG.info("[audio] OpenAL EFX not available: the vacuum filter uses volume only");
                        return;
                    }
                    filter = EXTEfx.alGenFilters();
                    EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
                    if (AL10.alGetError() != AL10.AL_NO_ERROR) {
                        state = -1;
                        Starhaven.LOG.info("[audio] OpenAL low-pass filter refused: the vacuum filter uses volume only");
                        return;
                    }
                    state = 1;
                    Starhaven.LOG.info("[audio] OpenAL EFX low-pass ready for the vacuum filter");
                }
                int source = ((ChannelAccessor) ch).starhaven$source();
                if (gainHF >= 0.999f) {
                    AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
                } else {
                    EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, 1f);
                    EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, Math.max(0.03f, gainHF));
                    AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, filter);
                }
                AL10.alGetError();
            } catch (Throwable t) {
                state = -1;
                Starhaven.LOG.warn("[audio] OpenAL EFX failed ({}): the vacuum filter uses volume only", t.toString());
            }
        }
    }
}

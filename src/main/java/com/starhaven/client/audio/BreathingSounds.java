package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.SurvivalTicker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Helmet breathing while the full suit is sealed against a hostile environment (no breathable air around you).
 * <p>
 * A breath is an inhale take, a short turn, an exhale take and a pause; the takes come from shuffle bags (6 calm, 4
 * heavy and 4 gasps per direction), each breath gets its own small pitch and level offset, and every interval is
 * randomised, so there is no loop to notice. The rhythm follows an "exertion" level that rises quickly with what you do
 * (resting 0, standing 0.1, walking 0.35, swimming 0.6, sprinting 0.85) and falls slowly afterwards, so you keep panting
 * for a while after a sprint. Oxygen changes the character: below the low warning breaths are heavier and quicker,
 * below the critical warning they become short strained gasps. Volume is the "Breathing" setting (times Minecraft's
 * Players slider); breathing sits well under warnings and music.
 */
public final class BreathingSounds {

    private enum Phase { IDLE, INHALE, TURN, EXHALE, PAUSE }

    private static final RandomSource RNG = RandomSource.create();
    private static Phase phase = Phase.IDLE;
    private static int wait;
    private static float exertion;
    private static int still;
    private static boolean active;
    private static SoundInstance playing;

    private BreathingSounds() {}

    /** Whether the helmet is sealed and breathing from the suit's own supply. */
    static boolean sealed(LocalPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator() && ClientState.air == Breathing.Air.VACUUM
            && Oxygen.wearsFullSuit(p);
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        boolean on = sealed(p) && !mc.isPaused();
        if (on != active) {
            active = on;
            AudioLog.log("breathing {}", on ? "starts (helmet sealed in vacuum)" : "stops");
            if (!on) stop();
            phase = Phase.IDLE;
            wait = on ? 10 + RNG.nextInt(20) : 0;
        }
        if (!on) return;
        float a = activity(p);
        exertion = Mth.clamp(exertion + (a - exertion) * (a > exertion ? 0.05f : 0.006f), 0f, 1f);
        if (--wait > 0) return;
        int total = Oxygen.total(p);
        boolean critical = total <= SurvivalTicker.WARN_CRITICAL;
        boolean low = total <= SurvivalTicker.WARN_LOW;
        float effort = Math.max(exertion, low ? 0.55f : 0f);
        // one breath cycle, in ticks: resting ~6 s, walking ~3.6 s, sprinting ~2.2 s, gasping ~1.4 s
        float cycle = critical ? 28f : Mth.lerp(effort, 120f, 44f);
        float jitter = 0.85f + 0.3f * RNG.nextFloat();
        switch (phase) {
            case IDLE, PAUSE -> {
                SoundEvent ev = critical ? ModSounds.BREATH_GASP : effort > 0.5f ? ModSounds.BREATH_INHALE_HEAVY : ModSounds.BREATH_INHALE;
                breathe(ev, effort, critical);
                phase = Phase.INHALE;
                wait = Math.round(cycle * (critical ? 0.45f : 0.32f) * jitter);
            }
            case INHALE -> {
                phase = Phase.TURN;
                wait = Math.round(cycle * 0.05f * jitter) + (RNG.nextFloat() < 0.15f && !critical ? 8 : 0);   // sometimes holds
            }
            case TURN -> {
                if (critical && RNG.nextFloat() < 0.5f) {           // gasps come in pairs, with a shaky release
                    breathe(ModSounds.BREATH_EXHALE_HEAVY, 1f, true);
                } else {
                    breathe(effort > 0.5f || critical ? ModSounds.BREATH_EXHALE_HEAVY : ModSounds.BREATH_EXHALE, effort, critical);
                }
                phase = Phase.EXHALE;
                wait = Math.round(cycle * 0.4f * jitter);
            }
            case EXHALE -> {
                phase = Phase.PAUSE;
                wait = Math.max(2, Math.round(cycle * 0.23f * (0.6f + 0.8f * RNG.nextFloat())));
            }
        }
    }

    /** What the body is doing right now, 0 (resting) .. 1. */
    private static float activity(LocalPlayer p) {
        double moved = p.getDeltaMovement().horizontalDistance();
        if (p.isSprinting()) return 0.85f;
        if (p.isSwimming() || p.isInWater() && moved > 0.02) return 0.6f;
        if (p.onClimbable() && Math.abs(p.getDeltaMovement().y) > 0.05) return 0.55f;
        if (moved > 0.03) {
            still = 0;
            return 0.35f;
        }
        if (p.isPassenger() || p.isShiftKeyDown() || ++still > 200) return 0f;        // seated, crouched, or long still
        return 0.1f;
    }

    private static void breathe(SoundEvent ev, float effort, boolean critical) {
        float vol = (critical ? 0.75f : 0.38f + 0.3f * effort) * (0.85f + 0.3f * RNG.nextFloat());
        float pitch = (0.94f + 0.12f * RNG.nextFloat()) * (critical ? 1.04f : 1f);
        playing = Sfx.head(ev, SoundSource.PLAYERS, vol, pitch);
        Minecraft.getInstance().getSoundManager().play(playing);
        AudioLog.log("breath {} effort {} vol {}", ev.getLocation().getPath(), String.format("%.2f", effort), String.format("%.2f", vol));
    }

    /** Stops the breath in progress (death, leaving the world, unsealing). */
    public static void stop() {
        if (playing != null) Minecraft.getInstance().getSoundManager().stop(playing);
        playing = null;
        phase = Phase.IDLE;
        active = false;
    }

    public static boolean active() {
        return active;
    }
}

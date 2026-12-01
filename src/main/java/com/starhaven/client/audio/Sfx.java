package com.starhaven.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

import java.util.HashMap;
import java.util.Map;

/**
 * One-shot helpers. Events with several takes are picked from a shuffle bag (never the same take twice in a row): the
 * instance gets a random source whose first {@code nextInt} is the chosen take, which is exactly how
 * {@link WeighedSoundEvents} picks (all takes have weight 1).
 */
public final class Sfx {

    private static final Map<SoundEvent, Integer> LAST = new HashMap<>();
    private static final RandomSource RNG = RandomSource.create();

    private Sfx() {}

    /** A non-positional sound "in the helmet" (breathing, warnings, suit). */
    public static SoundInstance head(SoundEvent ev, SoundSource src, float volume, float pitch) {
        return new SimpleSoundInstance(ev.getLocation(), src, volume, pitch, pick(ev), false, 0,
            SoundInstance.Attenuation.NONE, 0, 0, 0, true);
    }

    /** A positional one-shot in the world. */
    public static SoundInstance at(SoundEvent ev, SoundSource src, float volume, float pitch, double x, double y, double z) {
        return new SimpleSoundInstance(ev.getLocation(), src, volume, pitch, pick(ev), false, 0,
            SoundInstance.Attenuation.LINEAR, x, y, z, false);
    }

    public static void play(SoundInstance s) {
        Minecraft.getInstance().getSoundManager().play(s);
        if (AudioLog.ON) AudioLog.log("play {} vol {} pitch {}", s.getLocation(), String.format("%.2f", s.getVolume()),
            String.format("%.2f", s.getPitch()));
    }

    /** A random source that makes the event pick a take other than the last one. */
    static RandomSource pick(SoundEvent ev) {
        WeighedSoundEvents w = Minecraft.getInstance().getSoundManager().getSoundEvent(ev.getLocation());
        int n = w == null ? 1 : Math.max(1, w.getWeight());
        int last = LAST.getOrDefault(ev, -1);
        int k = RNG.nextInt(n);
        if (n > 1 && k == last) k = (k + 1 + RNG.nextInt(n - 1)) % n;
        LAST.put(ev, k);
        return new Pick(k);
    }

    /** The first nextInt(bound) returns the chosen index; everything after behaves like a normal random source. */
    private static final class Pick extends LegacyRandomSource {
        private int pick;

        Pick(int pick) {
            super(RNG.nextLong());
            this.pick = pick;
        }

        @Override
        public int nextInt(int bound) {
            if (pick >= 0) {
                int k = Math.min(pick, bound - 1);
                pick = -1;
                return k;
            }
            return super.nextInt(bound);
        }
    }
}

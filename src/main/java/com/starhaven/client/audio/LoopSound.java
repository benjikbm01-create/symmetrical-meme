package com.starhaven.client.audio;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * A seamless loop that is started once and then steered: its owner sets a target volume and pitch every tick and the
 * loop glides there (volume linearly over {@code fadeTicks}, pitch smoothly), following an entity or fixed in the
 * world or relative to the listener. {@link #release()} fades it out and stops it; it never restarts. A loop whose
 * entity is removed releases itself.
 */
public class LoopSound extends AbstractTickableSoundInstance {

    private final Entity follow;
    private final float fadeStep;
    private float targetVolume;
    private float targetPitch = 1f;
    private boolean releasing;
    final String tag;

    public LoopSound(String tag, SoundEvent ev, SoundSource src, Entity follow, boolean relative, float fadeTicks) {
        super(ev, src, SoundInstance.createUnseededRandom());
        this.tag = tag;
        this.follow = follow;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0f;
        this.relative = relative;
        this.attenuation = relative ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR;
        this.fadeStep = 1f / Math.max(1f, fadeTicks);
        if (follow != null) {
            this.x = follow.getX();
            this.y = follow.getY() + follow.getBbHeight() * 0.5;
            this.z = follow.getZ();
        }
    }

    public LoopSound at(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public void target(float volume, float pitch) {
        this.targetVolume = Math.max(0f, volume);
        this.targetPitch = Mth.clamp(pitch, 0.5f, 2f);
    }

    public float targetVolume() {
        return targetVolume;
    }

    /** Fade out and stop (the owner forgets the loop at once; the loop finishes its fade on its own). */
    public void release() {
        if (!releasing) AudioLog.log("loop {} release ({})", tag, location);
        releasing = true;
    }

    public boolean releasing() {
        return releasing;
    }

    /** Stop at once (death, leaving the world). */
    public void kill() {
        releasing = true;
        stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (follow != null) {
            if (follow.isRemoved()) releasing = true;
            else {
                x = follow.getX();
                y = follow.getY() + follow.getBbHeight() * 0.5;
                z = follow.getZ();
            }
        }
        float tv = releasing ? 0f : targetVolume;
        volume += Mth.clamp(tv - volume, -fadeStep, fadeStep);
        pitch += (targetPitch - pitch) * 0.15f;
        if (releasing && volume <= 0.001f) stop();
    }
}

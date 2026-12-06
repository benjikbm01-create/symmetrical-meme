package com.starhaven.creature;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Client animation state of one animal, as plain numbers (no client classes): the swim/walk/wing cycle and how hard it
 * is moving (advanced from the distance it moved each tick), the turning bend, the body pitch, the smoothed display
 * value (warning flash, feeding gape, grazing) and the smoothed rest amount (perched, curled up, buried). The client
 * animators in {@code client.creature.CreatureAnimations} read it; each base ticks it on the client only.
 */
public final class CreatureAnim {

    public float swimPhase, swimPhaseO, swimAmount, swimAmountO, bend, bendO, pitch, pitchO, glow, glowO, rest, restO;

    /** Stage 7J: entity event sent to watching clients when the animal bites or rakes (byte 4, unused by vanilla's base classes). */
    public static final byte STRIKE_EVENT = 4;
    /** Length of the strike clip in ticks. */
    public static final int STRIKE_TICKS = 8;
    /** Ticks since the last strike began, or -1 when none is playing. */
    private int strikeAge = -1;

    /** A strike just landed (the entity event arrived): the clip starts over. */
    public void strike() {
        strikeAge = 0;
    }

    /** Progress through the strike clip, 0..1 (0 when no strike is playing). */
    public float strike(float partial) {
        return strikeAge < 0 ? 0 : Mth.clamp((strikeAge + partial) / STRIKE_TICKS, 0, 1);
    }

    public boolean striking() {
        return strikeAge >= 0;
    }

    /**
     * @param refSpeed blocks per tick that count as "full speed" for this animal
     * @param display  the synced display value (0..100)
     * @param resting  whether it is perched / curled / buried right now
     */
    public void tick(Mob e, Species species, float refSpeed, int display, boolean resting) {
        swimPhaseO = swimPhase;
        swimAmountO = swimAmount;
        bendO = bend;
        pitchO = pitch;
        glowO = glow;
        restO = rest;
        double dx = e.getX() - e.xo, dy = e.getY() - e.yo, dz = e.getZ() - e.zo;
        float speed = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float target = Mth.clamp(speed / Math.max(1e-3f, refSpeed), 0, 1.4f);
        if (resting) target = 0;
        swimAmount += (target - swimAmount) * 0.15f;
        swimPhase += species.idleBeat() * (1 - rest * 0.8f) + species.beat() * Math.min(1.2f, swimAmount);
        if (swimPhase > Mth.TWO_PI * 64) swimPhase -= Mth.TWO_PI * 64;
        float turn = Mth.wrapDegrees(e.getYRot() - e.yRotO);
        bend += (Mth.clamp(turn / Math.max(1, species.turnRate()), -1, 1) - bend) * 0.2f;
        pitch += (Mth.clamp(e.getXRot(), -species.maxPitch(), species.maxPitch()) - pitch) * 0.25f;
        glow += (display / 100f - glow) * 0.3f;
        rest += ((resting ? 1 : 0) - rest) * 0.12f;
        if (strikeAge >= 0 && ++strikeAge > STRIKE_TICKS) strikeAge = -1;
    }
}

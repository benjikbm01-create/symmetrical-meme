package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;

/**
 * Journeys heard from aboard: the interstellar drive and the Odyssey's announcements.
 * <p>
 * The client already knows a journey has begun (the server's Transit packet: destination and length), but not where it
 * began, so this class remembers the last place the player (or the vessel they are aboard) stood still; a journey whose
 * destination belongs to another star is interstellar. Then: spool-up at once, the drive engages after six seconds and
 * its running loop holds the crossing, it disengages four seconds before the end, and an arrival phrase plays when the
 * journey ends. Aboard the Odyssey the departure (the vessel starts its ascent) is announced with the ship's chime.
 * Everything here is one-shot or a single steered loop; nothing restarts while it plays.
 */
public final class DriveSounds {

    private static final int ENGAGE_AFTER = 120, DISENGAGE_BEFORE = 80;

    private static String home = "";          // planet id of the last place we stood still
    private static String origin = "", dest;
    private static long seenStart = Long.MIN_VALUE;
    private static int seenTicks;
    private static boolean interstellar, engaged, disengaged, wasTransit, odysseyJourney;
    private static int elapsed;
    private static String lastVesselState = "";
    private static LoopSound loop;

    private DriveSounds() {}

    /** Default for {@link AudioHooks#INTERSTELLAR}: the journey under way crosses between stars. */
    public static boolean interstellarJourney() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && ClientState.inTransit(mc.level.getGameTime()) && interstellar;
    }

    /** The planet the journey under way started from ("" if unknown). */
    public static String origin() {
        return origin;
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        boolean transit = ClientState.inTransit(now);
        CompoundTag v = ClientState.vessel;
        String vstate = v == null ? "" : v.getString("state");
        boolean odyssey = AudioHooks.aboardOdyssey();
        if (!transit) {                                                   // remember where we stand still
            if (v != null && (vstate.equals("LANDED") || vstate.equals("LAUNCHING"))) home = v.getString("planet");
            else if (v == null && !mc.level.dimension().equals(com.starhaven.world.Planets.INTERIORS_KEY)) {
                String id = AudioHooks.planetId(Places.id(mc.level));
                if (!id.isEmpty()) home = id;
            }
        }
        // the Odyssey's departure is announced to everyone aboard
        if (odyssey && vstate.equals("LAUNCHING") && !lastVesselState.equals("LAUNCHING") && !lastVesselState.isEmpty()) {
            Sfx.play(Sfx.head(ModSounds.ODYSSEY_ANNOUNCE, SoundSource.NEUTRAL, 0.7f, 1f));
            MusicDirector.onOdysseyDeparture();
        }
        lastVesselState = vstate;
        // a journey begins (a new Transit packet: new destination or length, or a new start while not travelling)
        if (transit && (!ClientState.transitPlanet.equals(dest) || ClientState.transitTicks != seenTicks
            || ClientState.transitStart != seenStart && !wasTransit)) {
            dest = ClientState.transitPlanet;
            seenTicks = ClientState.transitTicks;
            origin = home;
            interstellar = !origin.isEmpty() && !AudioHooks.starOf(origin).equals(AudioHooks.starOf(dest));
            engaged = disengaged = false;
            elapsed = 0;
            odysseyJourney = odyssey;
            AudioLog.log("journey {} -> {} ({} s){}", origin.isEmpty() ? "?" : origin, dest, seenTicks / 20,
                interstellar ? ": interstellar" : "");
            if (interstellar) Sfx.play(Sfx.head(ModSounds.DRIVE_SPOOL_UP, SoundSource.NEUTRAL, 0.9f, 1f));
        }
        seenStart = ClientState.transitStart;
        if (transit) {
            elapsed++;
            long left = ClientState.transitStart + ClientState.transitTicks - now;
            if (interstellar && !engaged && elapsed >= ENGAGE_AFTER && left > DISENGAGE_BEFORE + 40) {
                engaged = true;
                Sfx.play(Sfx.head(ModSounds.DRIVE_ENGAGE, SoundSource.NEUTRAL, 1f, 1f));
                loop = new LoopSound("drive", ModSounds.DRIVE_INTERSTELLAR, SoundSource.NEUTRAL, null, true, 60);
                loop.target(odyssey ? 0.6f : 0.45f, 1f);
                mc.getSoundManager().play(loop);
            }
            if (engaged && !disengaged && left <= DISENGAGE_BEFORE) {
                disengaged = true;
                Sfx.play(Sfx.head(ModSounds.DRIVE_DISENGAGE, SoundSource.NEUTRAL, 0.9f, 1f));
                releaseLoop();
            }
        } else if (wasTransit) {                                          // the journey ended
            if (engaged && !disengaged) Sfx.play(Sfx.head(ModSounds.DRIVE_DISENGAGE, SoundSource.NEUTRAL, 0.9f, 1f));
            releaseLoop();
            if (interstellar || odysseyJourney) Sfx.play(Sfx.head(ModSounds.DRIVE_ARRIVAL, SoundSource.NEUTRAL, 0.8f, 1f));
            interstellar = engaged = disengaged = odysseyJourney = false;
        }
        wasTransit = transit;
    }

    private static void releaseLoop() {
        if (loop != null) loop.release();
        loop = null;
    }

    /** Death, leaving the world: the loop stops at once. A dimension change does not end a journey. */
    public static void stop() {
        if (loop != null) loop.kill();
        loop = null;
        engaged = false;
    }

    public static void reset() {
        stop();
        home = origin = "";
        dest = null;
        interstellar = disengaged = wasTransit = odysseyJourney = false;
        lastVesselState = "";
    }
}

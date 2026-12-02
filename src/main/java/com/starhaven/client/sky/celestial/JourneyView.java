package com.starhaven.client.sky.celestial;

import com.starhaven.client.ClientState;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 6: what the client knows about the journey it is on, read once a frame for the journey sky. Everything comes
 * from the server, so it is right after a reconnect or a server restart mid-journey:
 * <ul>
 *   <li>a shuttle crossing the transit lane: its synced state ticks (every tick) and journey ("place left|length");</li>
 *   <li>a Wayfarer or the Odyssey: the vessel status sent to the crew every second ({@code from}, {@code to},
 *       {@code elapsed}, {@code total}), advanced on the client's clock in between (no stepping).</li>
 * </ul>
 * The heading is the direction the ship's nose points (sky azimuth, 0 = north): the shuttle's yaw; a vessel's interior
 * cell always has its bow to the north.
 */
public final class JourneyView {

    /** The place left (null when unknown, e.g. a vessel record from before Stage 6) and the destination. */
    @Nullable public static Planet from;
    public static Planet to = Planets.EARTH;
    /** 0 at departure, 1 on arrival (fractional: interpolated between server updates). */
    public static float progress;
    /** Azimuth of the ship's nose in degrees (0 = north, 90 = east). */
    public static float heading;

    private JourneyView() {}

    /** Updates the view for this frame; false when the player is not on a timed journey (the sky is not a journey's). */
    public static boolean update(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Planets.isInterior(mc.level)) return false;
        if (mc.player.getVehicle() instanceof SkylarkEntity ship) {
            if (ship.state() != SkylarkEntity.State.TRANSIT) return false;
            var dest = ship.destination();
            Planet target = dest != null ? dest.planetOrEarth() : Planets.byId(String.valueOf(ClientState.transitPlanet)).orElse(null);
            if (target == null) return false;
            int total = ship.journeyTicks();
            if (total <= 0) total = Math.max(1, ClientState.transitTicks);
            to = target;
            from = Planets.byId(ship.journeyFrom()).orElse(null);
            progress = Mth.clamp((ship.stateTicks() + partial) / total, 0, 1);
            heading = Mth.rotLerp(partial, ship.yRotO, ship.getYRot()) + 180;   // yaw 0 faces south
            return true;
        }
        CompoundTag v = ClientState.vessel;
        if (v == null || !v.contains("to")) return false;
        String state = v.getString("state");
        if (state.equals("LANDED")) return false;
        Planet target = Planets.byId(v.getString("to")).orElse(null);
        if (target == null) return false;
        to = target;
        from = Planets.byId(v.getString("from")).orElse(null);
        heading = 0;   // the interior cell's bow faces north
        switch (state) {
            case "LAUNCHING" -> progress = 0;
            case "TRANSIT" -> {
                int total = Math.max(1, v.getInt("total"));
                double elapsed = v.getInt("elapsed") + Math.max(0, mc.level.getGameTime() - ClientState.vesselSeen) + partial;
                progress = (float) Mth.clamp(elapsed / total, 0, 1);
            }
            default -> progress = 1;   // ARRIVING: gliding into the destination's orbit
        }
        return true;
    }

    /** One line for logs and screenshot runs: the kind of journey, its progress and the two bodies' angular sizes
     *  as last drawn. */
    public static String describe() {
        return JourneySky.describe();
    }

    /** How every place in {@code Planets.ALL} looks on a journey ("place=body/texture/size from close by ..."). */
    public static String lookReport() {
        return JourneySky.lookReport();
    }
}

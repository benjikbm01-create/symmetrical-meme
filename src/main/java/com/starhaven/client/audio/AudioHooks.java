package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Stage 6 plug points for the client's audio. Other workstreams set these from their own client code (no change to the
 * audio managers needed); every default works without them, and every hook may be called each tick, so keep them
 * cheap and allocation-light.
 * <ul>
 *   <li>{@link #ODYSSEY_ROOM}: the Odyssey's room id at a position in {@code starhaven:vessel_interiors}, or null when the
 *       position is in no room or in a cell that is not an Odyssey. The Odyssey merge sets it from
 *       {@code OdysseyLayout.roomAt} on {@link #local local} coordinates. Room ids are matched to soundscapes by
 *       keyword ({@link OdysseyAcoustics#kindOf}); {@link OdysseyAcoustics#ROOM_KINDS} takes exact overrides.</li>
 *   <li>{@link #ABOARD_ODYSSEY}: whether the player is aboard the Odyssey (default: the synced vessel status says
 *       class "odyssey", or a room is found at the player's position).</li>
 *   <li>{@link #INTERSTELLAR}: whether the journey under way crosses between stars (default: the synced transit's
 *       destination belongs to another star than the place it started from, tracked on the client).</li>
 *   <li>{@link #DEEP_SPACE_SITE}: the kind of deep-space site at a dimension id and position ("derelict", "station",
 *       "nebula", "black_hole", "anomaly", "deep_space"), or null. Default: by keyword in the dimension id, so
 *       dimensions named like {@code starhaven:derelict_*} or {@code starhaven:nebula} work the day they exist. The
 *       position may be null (asking about the place as a whole).</li>
 * </ul>
 * Common code never sees this class.
 */
public final class AudioHooks {

    public static Function<BlockPos, String> ODYSSEY_ROOM = p -> null;
    public static BooleanSupplier ABOARD_ODYSSEY = AudioHooks::defaultAboardOdyssey;
    public static BooleanSupplier INTERSTELLAR = DriveSounds::interstellarJourney;
    public static BiFunction<String, BlockPos, String> DEEP_SPACE_SITE = AudioHooks::siteByName;

    private AudioHooks() {}

    /** Position relative to its vessel cell's origin ({@code x = cell * 128, y = 64, z = 0}), as OdysseyLayout uses. */
    public static BlockPos local(BlockPos interiorPos) {
        return new BlockPos(Math.floorMod(interiorPos.getX(), 128), interiorPos.getY() - 64, interiorPos.getZ());
    }

    public static boolean aboardOdyssey() {
        try {
            return ABOARD_ODYSSEY.getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean interstellar() {
        try {
            return INTERSTELLAR.getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The Odyssey room at a position, or null (never throws). */
    public static String room(BlockPos pos) {
        try {
            return ODYSSEY_ROOM.apply(pos);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String site(String dim, BlockPos pos) {
        try {
            return DEEP_SPACE_SITE.apply(dim, pos);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The synced status of the vessel the player is aboard (null when not aboard). */
    public static CompoundTag vessel() {
        return ClientState.vessel;
    }

    /** "LANDED", "LAUNCHING", "TRANSIT", "ARRIVING" (or "" when not aboard a vessel). */
    public static String vesselState() {
        CompoundTag v = ClientState.vessel;
        return v == null ? "" : v.getString("state");
    }

    private static boolean defaultAboardOdyssey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.level.dimension().equals(Planets.INTERIORS_KEY)) return false;
        CompoundTag v = ClientState.vessel;
        if (v != null && "odyssey".equals(v.getString("class"))) return true;
        return room(mc.player.blockPosition()) != null;
    }

    private static String siteByName(String dim, BlockPos pos) {
        if (dim == null || !dim.startsWith("starhaven:")) return null;
        String p = dim.substring(10);
        if (p.contains("derelict") || p.contains("wreck")) return "derelict";
        if (p.contains("abandoned") || p.contains("station") && !p.contains("orbit")) return "station";
        if (p.contains("nebula")) return "nebula";
        if (p.contains("black_hole") || p.contains("event_horizon") || p.contains("singularity")) return "black_hole";
        if (p.contains("anomaly")) return "anomaly";
        if (p.contains("deep_space")) return "deep_space";
        return null;
    }

    /** The planet a dimension id stands for: a registered planet, else (for planned worlds) the id's path. */
    public static String planetId(String dim) {
        ResourceLocation loc = ResourceLocation.tryParse(dim);
        if (loc == null) return "";
        for (Planet p : Planets.ALL) if (p.dimension().location().equals(loc)) return p.id();
        return "starhaven".equals(loc.getNamespace()) ? loc.getPath() : "";
    }

    /** The star a planet id belongs to ("sol" for unknown ids). */
    public static String starOf(String planetId) {
        Optional<Planet> p = Planets.byId(planetId);
        return p.map(pl -> Planets.star(pl).id()).orElse("sol");
    }
}

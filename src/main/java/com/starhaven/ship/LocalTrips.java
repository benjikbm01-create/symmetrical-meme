package com.starhaven.ship;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stage 7K: travel on the world the ship is on, without manual flight (docs/STAGE7_AMENDMENT_FLIGHT.md).
 * <ul>
 *   <li><b>Landing-pad trips</b>: to a Docking Port pad on the same planet that the pilot has physically visited and
 *       established ({@link Dock#established}). Fuel and time grow with the distance; takeoff, the suborbital hop and
 *       the landing are automatic (the ordinary journey states: countdown, launch, the transit lane, the descent).</li>
 *   <li><b>Orbital repositioning</b>: up to orbit and down again near approximate coordinates chosen in Navigation. The
 *       target is validated before departure and the landing ground is surveyed during the countdown; normal takeoff
 *       and landing fuel. In an orbit the same choice moves the ship to another spot of open space (station-keeping).</li>
 * </ul>
 * Nothing here reveals the world: the landing survey looks only at terrain, and the lists show only pads the pilot
 * established and the pilot's own landing sites.
 */
public final class LocalTrips {

    /** A pad closer than this is reached by ground maneuvering (or the Docking Port's hop), not by a trip. */
    public static final int PAD_MIN_DISTANCE = 24;
    /** Orbital repositioning: at least this far (closer: a rover, ground maneuvering or a pad trip) ... */
    public static final int REGION_MIN_DISTANCE = 300;
    /** In an orbit a repositioning can be shorter (station-keeping near a derelict, then a spacewalk across). */
    public static final int ORBIT_MIN_DISTANCE = 100;
    /** The distances Navigation offers in each of eight directions: on a surface, and in an orbit. */
    public static final int[] SURFACE_RINGS = {500, 1000, 2000, 4000}, ORBIT_RINGS = {150, 300, 600, 1200};
    /** ... and at most this far from where the ship stands. */
    public static final int REGION_MAX_DISTANCE = 30_000;
    /** How far from the chosen coordinates the landing survey looks for safe ground. */
    public static final int SITE_SEARCH = 48;

    /** PAD: a landing-pad trip; REGION: orbital repositioning; WRECK: a hop to a sighted derelict in orbit ({@link Derelicts}). */
    public enum Kind { PAD, REGION, WRECK }

    /** One choice in Navigation's Surface tab. */
    public record Trip(Kind kind, Destination destination, Component name, int fuel, int ticks, int distance,
                       @Nullable Component problem) {}

    private LocalTrips() {}

    // ------------------------------------------------------------------ what a destination is

    /** The kind of local trip {@code dest} is for this ship where it is, or null for an ordinary journey. */
    @Nullable
    public static Kind kind(SkylarkEntity ship, Destination dest) {
        if (!(ship.level() instanceof ServerLevel level)) return null;
        if (dest.wreck() >= 0) {
            com.starhaven.space.KnownWreck w = SpaceData.get(level.getServer()).wreck(dest.wreck());
            return w != null && w.dimension.equals(level.dimension()) && Planets.isOrbit(level) ? Kind.WRECK : null;
        }
        if (dest.region() != null) return Kind.REGION;
        if (dest.dock() < 0 || dest.newStation()) return null;
        Dock d = SpaceData.get(level.getServer()).dock(dest.dock());
        if (d == null || !d.dimension.equals(level.dimension()) || Planets.isOrbit(level)) return null;   // orbits: dock to dock stays a journey
        if (Planets.isInterior(level)) {
            VesselRecord carrier = hangarOf(ship);
            return carrier != null && d.vessel == carrier.id ? Kind.PAD : null;
        }
        return d.vessel < 0 ? Kind.PAD : null;
    }

    /** The Odyssey whose hangar the ship stands in (not the transit lane), or null. */
    @Nullable
    static VesselRecord hangarOf(SkylarkEntity ship) {
        if (!(ship.level() instanceof ServerLevel level) || !Planets.isInterior(level) || !ship.transitFromForTrips().isEmpty()) return null;
        return com.starhaven.odyssey.Odysseys.at(level, ship.blockPosition());
    }

    /** Where local trips can start: a planet's surface, an orbit (repositioning only) or an Odyssey's hangar (bays). */
    public static boolean available(SkylarkEntity ship) {
        if (!(ship.level() instanceof ServerLevel level)) return false;
        if (Planets.isInterior(level)) return hangarOf(ship) != null;
        return Planets.of(level.dimension()).isPresent();
    }

    // ------------------------------------------------------------------ costs

    /** Fuel of a pad trip over {@code distance} blocks: a short suborbital hop, never more than going via orbit. */
    public static int padFuel(ShipStats stats, Planet here, double gravity, int distance) {
        double g = Mth.clamp(gravity + 0.2, 0.4, 1.4);
        int f = (int) Math.ceil((10 + distance / 24.0) * stats.fuelFactor() * g - 1e-6);
        return Math.max(4, Math.min(f, regionFuel(stats, here)));
    }

    /** Lane time of a pad trip (the countdown, lift-off and descent come on top). */
    public static int padTicks(int distance) {
        return (int) Math.max(40, Math.round((40 + distance / 10.0) * StarhavenConfig.TRAVEL_TIME_PERCENT.get() / 100.0));
    }

    /** Normal takeoff and landing fuel: up to the orbit and back down (in an orbit: a short hop). */
    public static int regionFuel(ShipStats stats, Planet here) {
        if (here.orbit()) return Travel.fuelCost(stats, here, here);
        Planet orbit = Planets.orbitOf(here);
        int up = stats.fuelCost(here, orbit), down = stats.fuelCost(orbit, here);
        if (up < 0 || down < 0) return 2 * Travel.fuelCost(stats, here, here);
        return up + down;
    }

    /** Lane time of an orbital repositioning over {@code distance} blocks. */
    public static int regionTicks(Planet here, int distance) {
        return (int) Math.max(60, Math.round((Travel.ticks(here, here) + distance / 25.0) * StarhavenConfig.TRAVEL_TIME_PERCENT.get() / 100.0));
    }

    static int distance(Vec3 from, double x, double z) {
        return (int) Math.round(Math.sqrt((from.x - x) * (from.x - x) + (from.z - z) * (from.z - z)));
    }

    // ------------------------------------------------------------------ landing pads

    /** The pads this pilot can take the ship to from here, nearest first (only pads they established). */
    public static List<Trip> pads(SkylarkEntity ship, @Nullable ServerPlayer pilot) {
        List<Trip> out = new ArrayList<>();
        if (pilot == null || !(ship.level() instanceof ServerLevel level) || !available(ship) || Planets.isOrbit(level)) return out;
        VesselRecord carrier = Planets.isInterior(level) ? hangarOf(ship) : null;
        for (Dock d : SpaceData.get(level.getServer()).docks()) {
            if (!d.dimension.equals(level.dimension()) || d.id == ship.dockedAt()) continue;
            if (carrier != null ? d.vessel != carrier.id : d.vessel >= 0) continue;
            if (!d.allows(pilot) || !d.establishedFor(pilot.getUUID())) continue;   // never list a pad they have not visited
            Vec3 park = Docks.park(d.pos, d.facing, ship.shipClass());
            if (Math.abs(park.x - ship.getX()) < 1.5 && Math.abs(park.z - ship.getZ()) < 1.5) continue;   // the pad it stands on
            out.add(padTrip(ship, d, carrier));
        }
        out.sort(Comparator.comparingInt(Trip::distance));
        return out;
    }

    static Trip padTrip(SkylarkEntity ship, Dock d, @Nullable VesselRecord carrier) {
        ServerLevel level = (ServerLevel) ship.level();
        ShipClass c = ship.shipClass();
        Vec3 park = Docks.park(d.pos, d.facing, c);
        int dist = distance(ship.position(), park.x, park.z);
        Planet here = ship.planet();
        int fuel = padFuel(ship.stats(), here, Planets.gravity(level), dist);
        Component problem = null;
        if (carrier == null && dist < PAD_MIN_DISTANCE) problem = Component.translatable("trip.starhaven.pad_too_close", PAD_MIN_DISTANCE);
        var bay = carrier != null ? com.starhaven.odyssey.Odysseys.bayLayout(d.bay) : null;
        if (problem == null && bay != null && c.width > bay.maxWidth()) {
            problem = Component.translatable("odyssey.starhaven.bay_too_small", c.displayName(), bay.maxWidth());
        }
        if (problem == null && level.isLoaded(d.pos)) problem = Docks.padProblem(level, d, c, ship);
        if (problem == null) problem = Travel.shipProblem(ship.travelInfo(), fuel);
        Component name = carrier != null ? com.starhaven.odyssey.Odysseys.bayName(carrier, d) : Component.literal(d.name);
        return new Trip(Kind.PAD, Destination.dock(d, here), name, fuel, padTicks(dist), dist, problem);
    }

    // ------------------------------------------------------------------ regions

    /** Why orbital repositioning to about (x, z) is impossible from here, or null. Never looks at what is there. */
    @Nullable
    public static Component regionProblem(SkylarkEntity ship, int x, int z) {
        if (!(ship.level() instanceof ServerLevel level) || Planets.isInterior(level) || Planets.of(level.dimension()).isEmpty()) {
            return Component.translatable("trip.starhaven.region_not_here");
        }
        int dist = distance(ship.position(), x + 0.5, z + 0.5);
        int min = Planets.isOrbit(level) ? ORBIT_MIN_DISTANCE : REGION_MIN_DISTANCE;
        if (dist < min) return Component.translatable("trip.starhaven.region_too_close", min);
        if (dist > REGION_MAX_DISTANCE) return Component.translatable("trip.starhaven.region_too_far", String.format("%,d", REGION_MAX_DISTANCE));
        var border = level.getWorldBorder();
        if (!border.isWithinBounds(new BlockPos(x, 0, z)) || border.getDistanceToBorder(x + 0.5, z + 0.5) < SITE_SEARCH + 16) {
            return Component.translatable("trip.starhaven.region_border");
        }
        Planet here = ship.planet();
        int fuel = regionFuel(ship.stats(), here);
        Travel.Ship info = ship.travelInfo();
        if (!here.orbit()) {
            Component route = Travel.routeProblem(info, here, Travel.Kind.SURFACE, fuel);   // heat shield, pressure hull, range
            if (route != null) return route;
        }
        return Travel.shipProblem(info, fuel);
    }

    public static Trip regionTrip(SkylarkEntity ship, int x, int z) {
        Planet here = ship.planet();
        int dist = distance(ship.position(), x + 0.5, z + 0.5);
        return new Trip(Kind.REGION, Destination.region(here, new BlockPos(x, 0, z)),
            Component.translatable("trip.starhaven.region_name", x, z), regionFuel(ship.stats(), here), regionTicks(here, dist), dist,
            regionProblem(ship, x, z));
    }

    /** A trip's figures for a destination of this ship (validated), or null if it is not a local trip. */
    @Nullable
    public static Trip trip(SkylarkEntity ship, Destination dest) {
        Kind kind = kind(ship, dest);
        if (kind == null) return null;
        if (kind == Kind.REGION) return regionTrip(ship, dest.region().getX(), dest.region().getZ());
        ServerLevel level = (ServerLevel) ship.level();
        if (kind == Kind.WRECK) {   // only a wreck this pilot sighted; the spot beside it is worked out here, never taken from the client
            com.starhaven.space.KnownWreck w = SpaceData.get(level.getServer()).wreck(dest.wreck());
            Trip t = Derelicts.trip(ship, w);
            ServerPlayer pilot = ship.pilot();
            if (pilot == null || !w.seenBy(pilot.getUUID())) {
                return new Trip(t.kind(), t.destination(), t.name(), t.fuel(), t.ticks(), t.distance(), Component.translatable("trip.starhaven.wreck_unknown"));
            }
            return t;
        }
        Dock d = SpaceData.get(level.getServer()).dock(dest.dock());
        ServerPlayer pilot = ship.pilot();
        VesselRecord carrier = Planets.isInterior(level) ? hangarOf(ship) : null;
        Trip t = padTrip(ship, d, carrier);
        if (d.id == ship.dockedAt()) return new Trip(t.kind(), t.destination(), t.name(), t.fuel(), t.ticks(), t.distance(),
            Component.translatable("nav.starhaven.already_here"));
        if (pilot == null || !d.allows(pilot) || !d.establishedFor(pilot.getUUID())) {
            return new Trip(t.kind(), t.destination(), t.name(), t.fuel(), t.ticks(), t.distance(), Component.translatable("trip.starhaven.pad_unknown"));
        }
        return t;
    }

    // ------------------------------------------------------------------ the landing survey

    /** Starts loading the chunks around a repositioning target while the countdown runs (no stall at ignition). */
    public static void prepareSurvey(ServerLevel level, BlockPos target) {
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(target), 2, target.atY(64));
    }

    /**
     * Safe, unobstructed ground for a ship of this class near {@code target}: dry, level under the whole footprint,
     * nothing in the hull's space and open sky above. Searches outward up to {@link #SITE_SEARCH} blocks. In an orbit:
     * free space at the target's height. Looks only at terrain (never at structures, ores or creatures), so it can
     * neither reveal nor avoid anything hidden. Null if there is none.
     */
    @Nullable
    public static BlockPos findSite(ServerLevel level, BlockPos target, ShipClass c, @Nullable net.minecraft.world.entity.Entity self) {
        boolean orbit = Planets.isOrbit(level);
        int[] why = new int[4];   // not level ground, blocked, someone there, no open sky (logged when nothing fits)
        for (int r = 0; r <= SITE_SEARCH; r += 4) {
            for (int dx = -r; dx <= r; dx += 4) {
                for (int dz = -r; dz <= r; dz += 4) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = target.getX() + dx, z = target.getZ() + dz;
                    level.getChunk(x >> 4, z >> 4);
                    BlockPos site = orbit ? new BlockPos(x, target.getY(), z) : groundSite(level, x, z, c);
                    if (site == null) { why[0]++; continue; }
                    Vec3 at = Vec3.atBottomCenterOf(site);
                    AABB box = Docks.footprint(at, 0, c, Docks.padHeight(c) + 1);
                    if (!level.noCollision(box)) { why[1]++; continue; }
                    if (self != null ? !level.getEntities(self, box).isEmpty() : !level.getEntities((net.minecraft.world.entity.Entity) null, box).isEmpty()) { why[2]++; continue; }
                    if (!orbit && !Docks.skyClear(level, at, 0, c)) { why[3]++; continue; }
                    return site;
                }
            }
        }
        com.starhaven.Starhaven.LOG.info("[flight] no landing site within {} blocks of {} in {}: {} not level or dry, {} blocked, {} occupied, {} roofed",
            SITE_SEARCH, target.toShortString(), level.dimension().location(), why[0], why[1], why[2], why[3]);
        return null;
    }

    /**
     * The height a hull rests at over (x, z): the top of the highest block with a collision shape, ignoring a thin snow
     * layer, carpet or plants on it (the heightmap counts those, so snowy slopes would never be ground otherwise).
     */
    private static int groundHeight(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int i = 0; i < 3 && y > level.getMinBuildHeight() + 1; i++) {
            BlockPos p = new BlockPos(x, y - 1, z);
            var state = level.getBlockState(p);
            if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, p).isEmpty()) break;
            y--;
        }
        return y;
    }

    /** Level, dry ground under a footprint centred on (x, z), or null. */
    @Nullable
    private static BlockPos groundSite(ServerLevel level, int x, int z, ShipClass c) {
        int y = groundHeight(level, x, z);
        if (y <= level.getMinBuildHeight() + 1) return null;
        BlockPos below = new BlockPos(x, y - 1, z);
        if (!level.getFluidState(below).isEmpty() || !level.getFluidState(below.above()).isEmpty()) return null;
        if (level.getBlockState(below).is(com.starhaven.registry.ModBlocks.LIQUID_METHANE)) return null;
        if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return null;
        // nearly level: the centre, the corners and the middle of each side within two blocks of each other (the ship
        // rests on the highest; its gear takes the rest), and no water anywhere under it
        int hx = (c.width + 1) / 2, hz = (c.length + 1) / 2, max = y, min = y;
        for (int sx = -hx; sx <= hx; sx += Math.max(1, hx)) {
            for (int sz = -hz; sz <= hz; sz += Math.max(1, hz)) {
                int h = groundHeight(level, x + sx, z + sz);
                if (!level.getFluidState(new BlockPos(x + sx, h - 1, z + sz)).isEmpty()) return null;
                max = Math.max(max, h);
                min = Math.min(min, h);
                if (max - min > 2) return null;
            }
        }
        return new BlockPos(x, max, z);
    }
}

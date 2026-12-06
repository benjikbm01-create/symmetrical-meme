package com.starhaven.space;

import com.starhaven.ship.LandingSites;
import com.starhaven.ship.LocalTrips;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Journeys: which destinations a spacecraft can choose from where it is, what each costs, and where it actually
 * arrives. Shared by every spacecraft class.
 */
public final class Travel {

    /** Minimum hull integrity to depart. */
    public static final int MIN_CONDITION = 15;

    /** Keeps an arrival area loaded until the pilot's own view distance has taken over (transit + descent). */
    private static final TicketType<ChunkPos> ARRIVAL = TicketType.create("starhaven_arrival", Comparator.comparingLong(ChunkPos::toLong), 600);

    private Travel() {}

    /**
     * Generates and holds the chunks around an arrival point, entity-ticking, for 30 s. Without it a spacecraft added
     * to a freshly generated chunk could be unloaded (and its pilot dismounted) before the pilot's chunk tracking
     * catches up with the dimension change.
     */
    public static void holdArrival(ServerLevel level, Vec3 at) {
        ChunkPos c = new ChunkPos(BlockPos.containing(at));
        level.getChunk(c.x, c.z);
        level.getChunkSource().addRegionTicket(ARRIVAL, c, 2, c);
    }

    public enum Kind { SURFACE, DOCK, NEW_STATION, NO_STATION }

    /** One row of the navigation computer. */
    public record Option(Destination destination, Kind kind, Component name, String planet, int fuel, int ticks, long km,
                         int depotFuel, @Nullable Component problem) {}

    /**
     * The ship asking: its stats, where it is, its fuel and hull, whether it carries a station kit, and whether its crew
     * knows Deep-Space Navigation (needed to plot a course to Mars).
     */
    public record Ship(ShipStats stats, Planet here, int fuel, int condition, boolean hasStationKit, int dockedAt,
                       boolean deepSpace, @Nullable net.minecraft.server.level.ServerPlayer pilot, int energy) {
        /** Without a known battery level (shuttles: a drive's charge is paid as fuel, so energy never limits them). */
        public Ship(ShipStats stats, Planet here, int fuel, int condition, boolean hasStationKit, int dockedAt,
                    boolean deepSpace, @Nullable net.minecraft.server.level.ServerPlayer pilot) {
            this(stats, here, fuel, condition, hasStationKit, dockedAt, deepSpace, pilot, Integer.MAX_VALUE);
        }

        public Ship(ShipStats stats, Planet here, int fuel, int condition, boolean hasStationKit, int dockedAt, boolean deepSpace) {
            this(stats, here, fuel, condition, hasStationKit, dockedAt, deepSpace, null);
        }

        public Ship(ShipStats stats, Planet here, int fuel, int condition, boolean hasStationKit, int dockedAt) {
            this(stats, here, fuel, condition, hasStationKit, dockedAt, true, null);
        }
    }

    /** Fuel for a journey between two places, including short hops on the same body. */
    public static int fuelCost(ShipStats stats, Planet from, Planet to) {
        if (from.equals(to)) {
            int base = from.orbit() ? 40 : from == Planets.EARTH ? 200 : 80;
            return (int) Math.ceil(base * stats.fuelFactor() - 1e-6);
        }
        return stats.fuelCost(from, to);
    }

    /** "3 min 10 s", "45 s" — a journey's length in words. */
    public static Component duration(int ticks) {
        int s = Math.round(ticks / 20f);
        return s >= 60 ? Component.translatable("nav.starhaven.duration_min", s / 60, s % 60)
            : Component.translatable("nav.starhaven.duration_s", s);
    }

    /** Journey time with standard engines (see {@link Planets#transitTicks}) and the server's time scale. */
    public static int ticks(Planet from, Planet to) {
        if (from.equals(to)) return 60;
        return (int) Math.max(60, Math.round(Planets.transitTicks(from, to) * com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get() / 100.0));
    }

    /**
     * Journey time for this ship with its engines (Stage 6D, {@link com.starhaven.propulsion.Propulsion#ticks}): the Ion
     * Drive cuts every journey by 45 % (between stars 20 %), the Deep-Space Drive by 25 % between planets, the Fusion
     * Drive the cruise between planets to 35 %, the Fold Drive Mk II a crossing between stars to 65 %.
     */
    public static int ticks(Planet from, Planet to, ShipStats stats) {
        return com.starhaven.propulsion.Propulsion.ticks(from, to, stats, com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get());
    }

    /**
     * The charted route a pilot must know for a crossing between stars: the destination star's route, or, going home to
     * the Sun, the route of the star being left (you came that way). Halcyon keeps its Stage 5 research id.
     */
    public static String routeResearch(Planet from, Planet to) {
        Planets.Star target = Planets.star(to).equals(Planets.SOL) ? Planets.star(from) : Planets.star(to);
        return routeResearch(target);
    }

    public static String routeResearch(Planets.Star star) {
        return star.id().equals(Planets.HALCYON) ? com.starhaven.capstone.InterstellarNavArray.ROUTE : "research_route_" + star.id();
    }

    public static List<Option> options(MinecraftServer server, Ship ship) {
        SpaceData data = SpaceData.get(server);
        List<Option> out = new ArrayList<>();
        for (Planet p : Planets.ALL) {
            if (!p.orbit() && !p.equals(ship.here())) {
                out.add(option(ship, Destination.surface(p), Kind.SURFACE, p.displayName(), p, -1, null));
            }
        }
        Dock home = ship.dockedAt() >= 0 ? data.dock(ship.dockedAt()) : null;
        for (Dock d : data.docks()) {
            if (d.id == ship.dockedAt()) continue;
            // Stage 5: private pads stay private (not even listed for others); crew pads show for the crew
            if (ship.pilot() != null && !d.allows(ship.pilot())) continue;
            // Stage 6: a hangar bay is wherever its ship is parked (not listed while the ship travels, nor from inside it)
            Planet p = com.starhaven.odyssey.Odysseys.placeOf(server, d);
            if (p == null) continue;
            // Stage 7K: a shuttle reaches a pad on the surface it stands on by a landing-pad trip (Navigation's Surface
            // tab, only pads it has established), not by a journey through orbit
            if (d.vessel < 0 && !p.orbit() && p.equals(ship.here()) && ship.stats().ship().shuttle()) continue;
            if (d.vessel >= 0 && (!ship.stats().ship().shuttle() || home != null && home.vessel == d.vessel)) continue;
            Station s = d.station >= 0 ? data.station(d.station) : null;
            VesselRecord carrier = d.vessel >= 0 ? data.vessel(d.vessel) : null;
            Component name = carrier != null ? com.starhaven.odyssey.Odysseys.bayName(carrier, d)
                : s != null ? Component.literal(s.name + " — " + d.name) : Component.literal(d.name);
            Component problem = null;
            ServerLevel level = server.getLevel(d.dimension);
            if (level != null && level.isLoaded(d.pos) && !Docks.padClear(level, d, ship.stats().ship(), null)) {
                problem = Component.translatable("nav.starhaven.pad_busy");
            }
            var bay = carrier != null ? com.starhaven.odyssey.Odysseys.bayLayout(d.bay) : null;
            if (problem == null && bay != null && ship.stats().ship().width > bay.maxWidth()) {
                problem = Component.translatable("odyssey.starhaven.bay_too_small", ship.stats().ship().displayName(), bay.maxWidth());
            }
            out.add(option(ship, Destination.dock(d, p), Kind.DOCK, name, p, d.fuelSeen, problem));
        }
        for (Planet p : Planets.ALL) {
            if (!p.orbit()) continue;
            if (!com.starhaven.deepspace.DeepSpacePlaces.visibleTo(ship.pilot(), p)) continue;   // Stage 6H: deep space, once discovered
            if (ship.hasStationKit()) {
                out.add(option(ship, Destination.station(p), Kind.NEW_STATION,
                    Component.translatable("nav.starhaven.new_station", p.displayName()), p, -1, null));
            } else if (data.stations().stream().noneMatch(s -> s.orbit.equals(p.id()))) {
                Component why = !ship.stats().ship().shuttle() ? Component.translatable("nav.starhaven.found_with_shuttle")
                    : Component.translatable("nav.starhaven.needs_kit");
                out.add(new Option(Destination.surface(p), Kind.NO_STATION, p.displayName(), p.id(), -1, ticks(ship.here(), p, ship.stats()),
                    Planets.distanceKm(ship.here(), p), -1, why));
            }
        }
        return out;
    }

    private static Option option(Ship ship, Destination dest, Kind kind, Component name, Planet p, int depot, @Nullable Component problem) {
        int cost = fuelCost(ship.stats(), ship.here(), p);
        if (problem == null) problem = routeProblem(ship, p, kind, cost);
        if (problem == null) problem = shipProblem(ship, cost);
        if (problem == null && kind == Kind.NEW_STATION && !ship.stats().ship().shuttle()) {
            problem = Component.translatable("nav.starhaven.found_with_shuttle");
        }
        return new Option(dest, kind, name, p.id(), cost, ticks(ship.here(), p, ship.stats()), Planets.distanceKm(ship.here(), p), depot, problem);
    }

    /**
     * What a journey needs beyond fuel, explained in the navigation computer:
     * <ul>
     *   <li>leaving the Earth–Moon system: the course (Deep-Space Navigation research);</li>
     *   <li>Mercury and Venus, close to the Sun: Thermal Shielding;</li>
     *   <li>the Jupiter system's radiation belts: Radiation Shielding; Jupiter and Saturn: the Deep-Space Drive;</li>
     *   <li>landing through an atmosphere (Mars, Titan, Venus): a Heat Shield; Venus' surface: a Pressure Hull;</li>
     *   <li>a ship that can carry the fuel at all (else: a Fuel Pod, a bigger ship, or staging through an orbit).</li>
     * </ul>
     */
    @Nullable
    public static Component routeProblem(Ship ship, Planet p, Kind kind, int cost) {
        boolean leaving = !p.system().equals(ship.here().system());
        boolean deepSpace = leaving && !(p.system().equals("earth") && ship.here().system().equals("earth"));
        if (deepSpace && !ship.deepSpace()) {
            return Component.translatable(p.body().equals("mars") ? "nav.starhaven.mars_needs_research" : "nav.starhaven.needs_research", p.displayName());
        }
        if (Planets.interstellar(ship.here(), p)) {
            // the jump to another star: a Wayfarer with an Interstellar Drive, and a pilot who knows the charted route
            if (!ship.stats().ship().interstellarCapable()) return Component.translatable("nav.starhaven.interstellar_vessel", p.displayName());
            if (!com.starhaven.propulsion.Propulsion.hasStarDrive(ship.stats())) {   // Stage 6D: or the Fold Drive Mk II
                return Component.translatable("nav.starhaven.needs_upgrade", p.displayName(), Upgrade.INTERSTELLAR_DRIVE.item().getDescription());
            }
            if (ship.pilot() == null || !com.starhaven.discovery.Discoveries.knows(ship.pilot(), routeResearch(ship.here(), p))) {
                return Component.translatable("nav.starhaven.needs_route", p.displayName());
            }
        }
        if (leaving && (p.system().equals("mercury") || p.system().equals("venus")) && !ship.stats().has(Upgrade.THERMAL_SHIELDING)) {
            return Component.translatable("nav.starhaven.needs_upgrade", p.displayName(), Upgrade.THERMAL_SHIELDING.item().getDescription());
        }
        if (leaving && (p.system().equals("jupiter") || p.system().equals("saturn")) && !ship.stats().has(Upgrade.DEEP_SPACE_DRIVE)) {
            return Component.translatable("nav.starhaven.needs_upgrade", p.displayName(), Upgrade.DEEP_SPACE_DRIVE.item().getDescription());
        }
        if (leaving && p.system().equals("jupiter") && !ship.stats().has(Upgrade.RADIATION_SHIELDING)) {
            return Component.translatable("nav.starhaven.needs_upgrade", p.displayName(), Upgrade.RADIATION_SHIELDING.item().getDescription());
        }
        if (cost > ship.stats().fuelCapacity()) {
            return Component.translatable(p.body().equals("mars") ? "nav.starhaven.mars_out_of_range" : "nav.starhaven.out_of_range",
                cost, ship.stats().fuelCapacity());
        }
        if (kind == Kind.SURFACE && (p == Planets.MARS || p == Planets.TITAN || p == Planets.VENUS) && !ship.stats().has(Upgrade.HEAT_SHIELD)) {
            return Component.translatable(p == Planets.MARS ? "nav.starhaven.mars_needs_heat_shield" : "nav.starhaven.needs_heat_shield", p.displayName());
        }
        if (kind == Kind.SURFACE && p == Planets.VENUS && !ship.stats().has(Upgrade.PRESSURE_HULL)) {
            return Component.translatable("nav.starhaven.needs_upgrade", p.displayName(), Upgrade.PRESSURE_HULL.item().getDescription());
        }
        // Stage 6D: a fusion torch or a fold drive takes its charge from the battery at departure (nothing is made from nothing)
        int need = com.starhaven.propulsion.Propulsion.departureEnergy(ship.stats(), ship.here(), p,
            com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get());
        if (need > 0 && ship.energy() < need) {
            var engine = com.starhaven.propulsion.Propulsion.cruiseEngine(ship.stats(), com.starhaven.propulsion.Propulsion.leg(ship.here(), p));
            return Component.translatable("propulsion.starhaven.needs_energy", engine.displayName(), String.format("%,d", need),
                String.format("%,d", Math.max(0, ship.energy())));
        }
        return null;
    }

    @Nullable
    public static Component shipProblem(Ship ship, int cost) {
        if (ship.condition() < MIN_CONDITION) return Component.translatable("nav.starhaven.hull_critical", ship.condition());
        if (ship.fuel() < cost) return Component.translatable("nav.starhaven.need_fuel", cost - ship.fuel());
        return null;
    }

    /** Re-checks a chosen destination at departure (the list on screen may be stale). */
    @Nullable
    public static Option validate(MinecraftServer server, Ship ship, Destination dest) {
        for (Option o : options(server, ship)) {
            if (o.destination().equals(dest) && o.kind() != Kind.NO_STATION) return o;
        }
        return null;
    }

    // ------------------------------------------------------------------ arrival

    /** Where a ship actually arrives. */
    public record Arrival(ServerLevel level, Vec3 ground, float yaw, int dock, @Nullable Component note) {}

    /**
     * Works out the arrival point when the ship reaches its destination. Docks are re-checked (the pad may have been
     * blocked meanwhile); a new station is founded now. Never fails: if a dock is unusable the ship lands on open
     * ground nearby on that body (or, in an orbit without any usable dock, returns to the planet below).
     */
    public static Arrival arrive(MinecraftServer server, Destination dest, ShipClass ship, @Nullable BlockPos previousSite,
                                 BlockPos departure, float yaw, Entity self, String stationName) {
        SpaceData data = SpaceData.get(server);
        Planet planet = dest.planetOrEarth();
        ServerLevel level = server.getLevel(planet.dimension());
        if (level == null) level = server.overworld();
        if (dest.region() != null) {
            // Stage 7K: orbital repositioning - the ground surveyed at departure, checked again now (never fails)
            BlockPos site = LocalTrips.findSite(level, dest.region(), ship, self);
            if (site == null) site = LandingSites.find(level, null, dest.region());
            return new Arrival(level, Vec3.atBottomCenterOf(site), yaw, -1, null);
        }
        if (dest.newStation()) {
            Dock dock = Stations.found(level, planet, stationName);
            return new Arrival(level, Docks.park(dock.pos, dock.facing, ship), Docks.parkYaw(dock.facing), dock.id,
                Component.translatable("message.starhaven.station_founded", stationName));
        }
        if (dest.dock() >= 0) {
            Dock dock = data.dock(dest.dock());
            if (dock != null && dock.vessel >= 0) {
                // Stage 6: a hangar bay - only while its ship is parked in this orbit; a busy bay: another bay of the
                // same ship; otherwise the ordinary orbit fallbacks below (never onto a ship that has left)
                Planet at = com.starhaven.odyssey.Odysseys.placeOf(server, dock);
                ServerLevel dl = server.getLevel(dock.dimension);
                if (at != null && at.equals(planet) && dl != null) {
                    VesselRecord carrier = data.vessel(dock.vessel);
                    java.util.List<Dock> bays = new java.util.ArrayList<>(com.starhaven.odyssey.Odysseys.bays(server, carrier));
                    bays.remove(dock);
                    bays.add(0, dock);
                    for (Dock b : bays) {
                        var layout = com.starhaven.odyssey.Odysseys.bayLayout(b.bay);
                        if (layout != null && ship.width > layout.maxWidth()) continue;
                        if (Docks.padClear(dl, b, ship, self)) {
                            return new Arrival(dl, Docks.park(b.pos, b.facing, ship), Docks.parkYaw(b.facing), b.id,
                                b == dock ? null : Component.translatable("message.starhaven.diverted_dock", com.starhaven.odyssey.Odysseys.bayName(carrier, b)));
                        }
                    }
                }
                dock = null;   // fall back to the orbit's own docks or the surface below
            }
            if (dock != null) {
                ServerLevel dl = server.getLevel(dock.dimension);
                // (Stage 7K: on a planet the pad must also be open to the sky - the descent comes straight down)
                if (dl != null && Docks.padClear(dl, dock, ship, self) && (planet.orbit()
                    || Docks.skyClear(dl, Docks.park(dock.pos, dock.facing, ship), Docks.parkYaw(dock.facing), ship))) {
                    return new Arrival(dl, Docks.park(dock.pos, dock.facing, ship), Docks.parkYaw(dock.facing), dock.id, null);
                }
            }
            // Stage 5: a busy pad on a planet's surface: set down on clear ground beside it (never on a structure)
            if (dock != null && !planet.orbit()) {
                ServerLevel dl = server.getLevel(dock.dimension);
                if (dl != null) {
                    BlockPos site = LandingSites.find(dl, null, dock.pos.relative(dock.facing, 12));
                    return new Arrival(dl, Vec3.atBottomCenterOf(site), yaw, -1,
                        Component.translatable("message.starhaven.pad_busy_beside", dock.name));
                }
            }
            // Dock gone or blocked: another free dock of the same orbit, else open ground.
            for (Dock d : data.docks()) {
                if (!d.dimension.equals(planet.dimension()) || d.vessel >= 0) continue;
                ServerLevel dl = server.getLevel(d.dimension);
                if (dl != null && Docks.padClear(dl, d, ship, self)) {
                    return new Arrival(dl, Docks.park(d.pos, d.facing, ship), Docks.parkYaw(d.facing), d.id,
                        Component.translatable("message.starhaven.diverted_dock", d.name));
                }
            }
            if (planet.orbit()) {
                Planet below = Planets.surfaceOf(planet);
                ServerLevel bl = server.getLevel(below.dimension());
                BlockPos site = LandingSites.find(bl, null, departure);
                return new Arrival(bl, Vec3.atBottomCenterOf(site), yaw, -1, Component.translatable("message.starhaven.diverted_surface", below.displayName()));
            }
        }
        BlockPos site = LandingSites.find(level, previousSite, departure);
        return new Arrival(level, Vec3.atBottomCenterOf(site), yaw, -1, null);
    }
}

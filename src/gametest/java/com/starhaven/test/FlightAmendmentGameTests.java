package com.starhaven.test;

import com.starhaven.data.DataVersions;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.LocalTrips;
import com.starhaven.ship.Maneuvering;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Stage 7K (docs/STAGE7_AMENDMENT_FLIGHT.md): no manual local flight. Ground maneuvering's limits (radius, height,
 * cliffs, drops, water, collisions), the launch countdown (fuel held back, abort, nothing spent by a reload), landing-pad
 * establishment and trips (only established pads, size, obstruction, distance, fuel and time), orbital repositioning
 * (validation, safe terrain, nothing revealed), exploits (stepping out, a second launch, someone else's keys) and the
 * one-time migration of a ship an older world saved in manual flight. Whole trips through the lane run for real in the
 * dedicated-server self-test ({@code runSelftestFlight}).
 */
public class FlightAmendmentGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** An 8×8 stone floor (top at relative y 1) and a Skylark landed in its middle, the pilot aboard. */
    private static SkylarkEntity landedShip(GameTestHelper h, ServerPlayer pilot) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        SkylarkEntity ship = ModEntities.SKYLARK.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(4, 1, 4));
        ship.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(ship);
        ship.setFuel(500);
        if (pilot != null) {
            pilot.setGameMode(GameType.SURVIVAL);
            pilot.moveTo(at.x, at.y, at.z);
            check(pilot.startRiding(ship, true), "pilot seated");
        }
        return ship;
    }

    // ------------------------------------------------------------------ ground maneuvering

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60, batch = "flight7k_limits", skyAccess = true)
    public void maneuverLimits(GameTestHelper h) {
        SkylarkEntity ship = landedShip(h, null);
        Vec3 landed = ship.position();
        double[] ground = {landed.y, landed.y};
        // hovering as when maneuvering (nose +z: the hull is 3 wide in x, 5 long in z; ground samples at its corners)
        Vec3 here = landed.add(0, Maneuvering.HOVER, 0);
        ship.setPos(here);
        // the radius: a move that ends more than 24 blocks from the landing spot is refused (a move back is allowed)
        Vec3 anchorFar = here.add(-Maneuvering.RADIUS - 0.5, 0, 0);
        check(Maneuvering.check(ship, here.add(0.1, 0, 0), 0, ground, anchorFar) == Maneuvering.Limit.RADIUS, "past the radius");
        check(Maneuvering.check(ship, here.add(-0.1, 0, 0), 0, ground, anchorFar) == Maneuvering.Limit.NONE, "back towards the spot is fine");
        // a one-block step is ground to follow; a three-block wall is a cliff
        for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(7, 1, z), Blocks.STONE);
        Maneuvering.Limit step = Maneuvering.check(ship, here.add(2.0, 0, 0), 0, ground, here);
        check(step == Maneuvering.Limit.NONE, "a one-block step: " + step);
        for (int z = 0; z < 8; z++) for (int y = 2; y <= 3; y++) h.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        Maneuvering.Limit wall = Maneuvering.check(ship, here.add(2.0, 0, 0), 0, ground, here);
        check(wall == Maneuvering.Limit.CLIFF, "a cliff is not climbed: " + wall);
        // a drop: the hull's middle over a deep hole is not gone over (resting on the edge is fine)
        for (int x = 0; x <= 2; x++) for (int z = 0; z < 8; z++) for (int y = -6; y <= 0; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        Maneuvering.Limit drop = Maneuvering.check(ship, here.add(-2.0, 0, 0), 0, ground, here);
        check(drop == Maneuvering.Limit.DROP, "a drop is not gone over: " + drop);
        // water is not ground (nose west: the hull's long side along x, its corners at z + 3.1)
        for (int x = 3; x < 7; x++) h.setBlock(new BlockPos(x, 0, 7), Blocks.WATER);
        Maneuvering.Limit wet = Maneuvering.check(ship, here.add(0.5, 0, 2.0), 90, ground, here);
        check(wet == Maneuvering.Limit.WATER, "no parking over water: " + wet);
        // a creature tall enough to reach the hull stops it
        var golem = EntityType.IRON_GOLEM.create(h.getLevel());
        Vec3 at = landed.add(0, 0, -2.9);
        golem.moveTo(at.x, at.y, at.z, 0, 0);
        golem.setNoAi(true);
        h.getLevel().addFreshEntity(golem);
        Maneuvering.Limit blocked = Maneuvering.check(ship, here.add(0, 0, -0.4), 0, ground, here);
        check(blocked == Maneuvering.Limit.OBSTACLE, "a creature in the way: " + blocked);
        golem.discard();
        h.succeed();
    }

    /** Live: the hover stays low, the pilot cannot step out, a little fuel burns, and setting down keeps the landing spot. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260, batch = "flight7k_hover", skyAccess = true)
    public void maneuverHoverSetDown(GameTestHelper h) {
        ServerPlayer pilot = h.makeMockServerPlayerInLevel();
        SkylarkEntity ship = landedShip(h, pilot);
        double floor = ship.getY();
        h.runAfterDelay(3, () -> {
            ServerPlayer other = h.makeMockServerPlayerInLevel();
            ship.command(other, "maneuver");
            check(ship.state() == SkylarkEntity.State.LANDED, "only the pilot's key counts");
            ship.command(pilot, "maneuver");
            check(ship.state() == SkylarkEntity.State.MANEUVER, "maneuvering: " + ship.state());
            check(ship.getControllingPassenger() == null, "the server moves the ship (no client control, no stale base)");
            check(ship.parkAnchor() != null, "the landing spot is the anchor");
            pilot.setShiftKeyDown(true);
            pilot.rideTick();
            check(pilot.getVehicle() == ship, "nobody steps out while hovering");
            pilot.setShiftKeyDown(false);
        });
        for (int i = 5; i < 160; i += 4) {
            h.runAfterDelay(i, () -> ship.maneuverInput(pilot, 0, 1, 0));   // slide sideways, held
        }
        h.runAfterDelay(80, () -> {
            double up = ship.getY() - floor;
            check(up > 0.5 && up <= Maneuvering.MAX_HOVER + 1e-6, "a low hover: " + up);
            check(ship.position().distanceTo(ship.parkAnchor()) <= Maneuvering.RADIUS + 0.5, "near the landing spot");
        });
        h.runAfterDelay(170, () -> {
            int burned = 500 - ship.fuel();
            check(burned >= 1 && burned <= 6, "a little fuel: " + burned);
            Vec3 anchor = ship.parkAnchor();
            ship.command(pilot, "maneuver");
            check(ship.state() == SkylarkEntity.State.DESCENDING, "setting down: " + ship.state());
            h.runAfterDelay(60, () -> {
                check(ship.state() == SkylarkEntity.State.LANDED, "down again: " + ship.state());
                check(ship.parkAnchor().equals(anchor), "a set-down does not move the area (no chaining across a world)");
                check(ship.hasPassenger(pilot), "the pilot is still aboard");
                h.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ the countdown

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 180, skyAccess = true)
    public void countdownHoldsFuelAndAborts(GameTestHelper h) {
        ServerPlayer pilot = h.makeMockServerPlayerInLevel();
        SkylarkEntity ship = landedShip(h, pilot);
        ship.setFuel(900);
        Destination moon = Destination.surface(Planets.MOON);
        h.runAfterDelay(3, () -> {
            var why = ship.beginLaunch(moon);
            check(why == null, "countdown starts: " + (why == null ? "" : why.getString()));
            check(ship.state() == SkylarkEntity.State.COUNTDOWN && ship.departing(), "counting down");
            int held = ship.reservedFuel();
            check(held > 0 && ship.fuel() == 900 - held, "the journey's fuel is held back: " + held);
            check(ship.beginLaunch(moon) != null && ship.fuel() == 900 - held, "no second countdown, nothing held twice");
            pilot.setShiftKeyDown(true);
            pilot.rideTick();
            check(pilot.getVehicle() == ship, "nobody steps out during the countdown");
            pilot.setShiftKeyDown(false);
            // a save during the countdown spends nothing: the tanks are saved full and it loads landed
            CompoundTag saved = ship.saveWithoutId(new CompoundTag());
            check(saved.getInt("Fuel") == 900, "saved with every unit: " + saved.getInt("Fuel"));
            check(saved.getList("Crew", Tag.TAG_INT_ARRAY).size() == 1, "the crew is saved with the ship (seated again after a restart)");
            SkylarkEntity copy = ModEntities.SKYLARK.create(h.getLevel());
            copy.load(saved);
            check(copy.state() == SkylarkEntity.State.LANDED && copy.fuel() == 900, "loads landed and full: " + copy.state() + " " + copy.fuel());
            ship.command(pilot, "maneuver");   // G aborts
            check(ship.state() == SkylarkEntity.State.LANDED && ship.fuel() == 900, "aborted, fuel back: " + ship.fuel());
            check(ship.beginLaunch(moon) == null, "a new countdown");
        });
        h.runAfterDelay(3 + SkylarkEntity.COUNTDOWN_TICKS + 5, () -> {
            check(ship.state() == SkylarkEntity.State.LAUNCHING, "ignition at zero: " + ship.state());
            check(ship.flightPhase() == SkylarkEntity.FlightPhase.IGNITION, "held down while thrust builds: " + ship.flightPhase());
            check(ship.reservedFuel() == 0, "nothing held back any more");
            pilot.stopRiding();
            ship.discard();   // no journey to the Moon out of a GameTest
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ landing pads

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60, batch = "flight7k_pads", skyAccess = true)
    public void padEstablishAndName(GameTestHelper h) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos portRel = new BlockPos(1, 1, 4);
        h.setBlock(portRel, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.EAST));
        BlockPos port = h.absolutePos(portRel);
        ServerPlayer a = h.makeMockServerPlayerInLevel(), b = h.makeMockServerPlayerInLevel();
        a.moveTo(port.getX() + 0.5, port.getY(), port.getZ() + 2.5);
        b.moveTo(port.getX() + 0.5, port.getY(), port.getZ() + 2.5);
        var be = (com.starhaven.machine.DockingPortBlockEntity) h.getLevel().getBlockEntity(port);
        Dock d = be.ensureRegistered(null);
        check(!d.establishedFor(b.getUUID()), "nobody has established it yet");
        Vec3 parkAt = Docks.park(d.pos, d.facing, ShipClass.SKYLARK);
        // test batches share their first grid slot, and the GameTest runner encloses tests in barrier blocks: a barrier
        // left above this slot by an earlier batch (seen once at y+359 after a merge changed the batch order) reads as
        // a roof. Open the sky over the pad first; what was removed is logged
        var level = h.getLevel();
        java.util.Set<String> leftovers = new java.util.TreeSet<>();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            for (int y = port.getY() + 2; y < level.getMaxBuildHeight(); y++) {
                BlockPos at = BlockPos.containing(parkAt.x + x, y, parkAt.z + z);
                if (!level.getBlockState(at).isAir()) {
                    leftovers.add(level.getBlockState(at).getBlock().getDescriptionId() + "@" + (y - port.getY()));
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        if (!leftovers.isEmpty()) com.starhaven.Starhaven.LOG.info("[gametest] padEstablishAndName cleared blocks above the pad: {}",
            leftovers.size() > 12 ? leftovers.stream().limit(12).toList() + " ..." : leftovers);
        check(Docks.establishProblem(h.getLevel(), d) == null, "a clear pad under open sky: " + Docks.establishProblem(h.getLevel(), d)
            + " (pad at " + parkAt + ", sky height there " + h.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
            (int) Math.floor(parkAt.x), (int) Math.floor(parkAt.z)) + ")");
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(port));
        Panels.act(b, Panels.DOCK, ref, "establish", "Quarry Pad");
        check(d.establishedFor(b.getUUID()) && !d.establishedFor(a.getUUID()), "established for the player who did it only");
        check(d.name.equals("Quarry Pad"), "named: " + d.name);   // b looks after an ownerless pad now
        Panels.act(a, Panels.DOCK, ref, "establish", "Mine");
        check(d.establishedFor(a.getUUID()) && d.name.equals("Quarry Pad"), "a second visitor establishes it but cannot rename it: " + d.name);
        // a roof over the pad: an automated landing needs open sky
        Vec3 park = Docks.park(d.pos, d.facing, ShipClass.SKYLARK);
        BlockPos roof = BlockPos.containing(park.x, park.y + 7, park.z);
        h.getLevel().setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        check(Docks.establishProblem(h.getLevel(), d) != null, "a roofed pad cannot be established");
        h.getLevel().setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60, batch = "flight7k_trips", skyAccess = true)
    public void padTripsOnlyToEstablishedPads(GameTestHelper h) {
        ServerPlayer pilot = h.makeMockServerPlayerInLevel();
        SkylarkEntity ship = landedShip(h, pilot);
        SpaceData data = SpaceData.get(h.getLevel().getServer());
        // pads up in the open air (nothing of other tests around): 60 blocks east, and one only 10 blocks away
        BlockPos far = ship.blockPosition().offset(60, 40, 0), near = ship.blockPosition().offset(0, 40, 10);
        Dock farDock = data.addDock("Far Pad", h.getLevel().dimension(), far, Direction.NORTH, -1);
        Dock nearDock = data.addDock("Near Pad", h.getLevel().dimension(), near, Direction.NORTH, -1);
        try {
            check(LocalTrips.pads(ship, pilot).stream().noneMatch(t -> t.destination().dock() == farDock.id), "an unvisited pad is never listed");
            Destination toFar = Destination.dock(farDock, Planets.EARTH);
            check(ship.launchProblem(toFar) != null, "and cannot be launched to: unknown pad");
            farDock.established.add(pilot.getUUID());
            nearDock.established.add(pilot.getUUID());
            LocalTrips.Trip trip = LocalTrips.pads(ship, pilot).stream().filter(t -> t.destination().dock() == farDock.id).findFirst().orElseThrow();
            check(trip.kind() == LocalTrips.Kind.PAD && trip.problem() == null, "established: a pad trip: " + trip.problem());
            int expect = LocalTrips.padFuel(ship.stats(), Planets.EARTH, Planets.gravity(h.getLevel()), trip.distance());
            check(trip.fuel() == expect && trip.fuel() < LocalTrips.regionFuel(ship.stats(), Planets.EARTH), "distance fuel, below a trip by orbit: " + trip.fuel());
            check(trip.ticks() == LocalTrips.padTicks(trip.distance()), "distance time");
            LocalTrips.Trip shortHop = LocalTrips.trip(ship, Destination.dock(nearDock, Planets.EARTH));
            check(shortHop != null && shortHop.problem() != null, "closer than 24 blocks: maneuver instead");
            // the Condor needs a 7-wide pad: an obstruction beside the pad blocks the bigger ship only
            Vec3 park = Docks.park(far, Direction.NORTH, ShipClass.CONDOR);
            h.getLevel().setBlockAndUpdate(BlockPos.containing(park.x + 3, park.y + 1, park.z), Blocks.STONE.defaultBlockState());
            check(Docks.padProblem(h.getLevel(), farDock, ShipClass.CONDOR, null) != null, "too small for a Condor now");
            check(Docks.padProblem(h.getLevel(), farDock, ShipClass.SKYLARK, null) == null, "still fits a Skylark");
            h.getLevel().setBlockAndUpdate(BlockPos.containing(park.x + 3, park.y + 1, park.z), Blocks.AIR.defaultBlockState());
            // not enough fuel
            ship.setFuel(trip.fuel() - 1);
            check(ship.launchProblem(toFar) != null, "short of fuel: refused");
            ship.setFuel(500);
            // a launch is a countdown first; the fuel is the trip's
            var why = ship.beginLaunch(toFar);
            check(why == null && ship.fuel() == 500 - trip.fuel(), "countdown to the pad, fuel held: " + ship.fuel() + " " + (why == null ? "" : why.getString()));
            ship.abortCountdown(net.minecraft.network.chat.Component.literal("test"));
            check(ship.fuel() == 500, "abort gives it all back");
        } finally {
            data.removeDock(farDock);
            data.removeDock(nearDock);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ orbital repositioning

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "flight7k_region", skyAccess = true)
    public void regionValidationAndSafeGround(GameTestHelper h) {
        ServerPlayer pilot = h.makeMockServerPlayerInLevel();
        SkylarkEntity ship = landedShip(h, pilot);
        int x = ship.getBlockX(), z = ship.getBlockZ();
        ship.setFuel(ship.stats().fuelCapacity());
        check(LocalTrips.regionProblem(ship, x + 100, z) != null, "too close for an orbital trip");
        check(LocalTrips.regionProblem(ship, x + LocalTrips.REGION_MAX_DISTANCE + 10, z) != null, "too far");
        LocalTrips.Trip trip = LocalTrips.regionTrip(ship, x + 600, z);
        check(trip.problem() == null, "600 blocks east: fine: " + trip.problem());
        int up = ship.stats().fuelCost(Planets.EARTH, Planets.EARTH_ORBIT), down = ship.stats().fuelCost(Planets.EARTH_ORBIT, Planets.EARTH);
        check(trip.fuel() == up + down, "normal take-off and landing fuel: " + trip.fuel() + " vs " + (up + down));
        // safe ground: a pool where you pointed - the site is found on dry ground nearby, with open sky
        BlockPos target = h.absolutePos(new BlockPos(4, 1, 4));
        BlockPos site = LocalTrips.findSite(h.getLevel(), target, ShipClass.SKYLARK, ship);
        check(site != null, "safe ground found near the test floor");
        check(h.getLevel().getFluidState(site.below()).isEmpty(), "dry");
        check(Docks.skyClear(h.getLevel(), Vec3.atBottomCenterOf(site), 0, ShipClass.SKYLARK), "open sky");
        // what Navigation sends about regions: only where and what it costs (no structures, ores or creatures)
        CompoundTag nav = new CompoundTag();
        nav.putInt("ship", ship.getId());
        var tag = Panels.build(pilot, Panels.NAV, nav);
        check(tag != null && tag.contains("local"), "Navigation has a Surface tab here");
        Set<String> allowed = Set.of("dest", "kind", "name", "fuel", "ticks", "blocks", "problem", "dir", "dist", "dx", "dz");
        var regions = tag.getCompound("local").getList("regions", Tag.TAG_COMPOUND);
        check(regions.size() == 32, "eight directions, four distances: " + regions.size());
        for (Tag t : regions) {
            for (String key : ((CompoundTag) t).getAllKeys()) check(allowed.contains(key), "a region says nothing else: " + key);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ derelict satellites (7C wrecks without local flight)

    /**
     * A real Stage 7C wreck (the lunar orbit's configured feature) placed in the lunar orbit: once sighted it is a
     * destination of the pilot who saw it (and nobody else), the hop's fuel and time follow the distance like a pad
     * trip, the ship keeps station on free space beside it, and the sighting survives a save and load. The GameTest
     * server has no Starhaven dimensions, so here the wreck drifts high above the (flat) test level; the whole hop in a
     * real lunar orbit runs in the dedicated-server self-test ({@code runSelftestFlightB}).
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "flight7k_wreck", skyAccess = true)
    public void derelictSightedBecomesDestination(GameTestHelper h) {
        var server = h.getLevel().getServer();
        net.minecraft.server.level.ServerLevel lunar = server.getLevel(Planets.LUNAR_ORBIT_KEY);
        net.minecraft.server.level.ServerLevel orbit = lunar != null ? lunar : h.getLevel();
        BlockPos origin = new BlockPos(9_040, 100, 9_040);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) orbit.getChunk((origin.getX() >> 4) + dx, (origin.getZ() >> 4) + dz);
        var feature = orbit.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
            .get(com.starhaven.Starhaven.id("wreck_lunar_orbit"));
        check(feature != null, "the lunar orbit's wreck feature");
        check(feature.place(orbit, orbit.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(7), origin), "a wreck placed");
        BlockPos barrel = null;
        for (var be : orbit.getChunkAt(origin).getBlockEntities().values()) {
            if (be instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity && com.starhaven.ship.Derelicts.isWreck(orbit, be.getBlockPos())) barrel = be.getBlockPos();
        }
        check(barrel != null, "the wreck's salvage barrel is recognised");
        // a Kestrel keeping station 60 blocks east of it, and two players: one who sights it, one who does not
        SkylarkEntity ship = ModEntities.KESTREL.create(orbit);
        ship.moveTo(barrel.getX() + 60.5, barrel.getY() - 1, barrel.getZ() + 0.5, 0, 0);
        orbit.addFreshEntity(ship);
        ship.setFuel(ship.stats().fuelCapacity());
        ServerPlayer seer = h.makeMockServerPlayerInLevel(), other = h.makeMockServerPlayerInLevel();
        SpaceData data = SpaceData.get(server);
        check(com.starhaven.ship.Derelicts.record(seer, orbit, barrel), "sighted: new to them");
        check(!com.starhaven.ship.Derelicts.record(seer, orbit, barrel), "sighting it again changes nothing");
        var w = data.wreckAt(orbit.dimension(), barrel);
        check(w != null && w.seenBy(seer.getUUID()) && !w.seenBy(other.getUUID()), "only the one who saw it knows it");
        // the hop: a WRECK trip with distance-based fuel and time; its code round-trips
        LocalTrips.Trip trip = com.starhaven.ship.Derelicts.trip(ship, w);
        check(trip.kind() == LocalTrips.Kind.WRECK && trip.problem() == null, "a wreck trip: " + trip.problem());
        check(Math.abs(trip.distance() - 60) <= 1, "60 blocks: " + trip.distance());
        check(trip.fuel() == LocalTrips.padFuel(ship.stats(), ship.planet(), Planets.gravity(orbit), trip.distance()), "pad-trip fuel");
        check(trip.ticks() == LocalTrips.padTicks(trip.distance()), "pad-trip time");
        Destination dest = trip.destination();
        check(dest.wreck() == w.id && Destination.decode(dest.encode()).equals(dest), "the destination code round-trips: " + dest.encode());
        if (lunar != null) {
            check(LocalTrips.kind(ship, dest) == LocalTrips.Kind.WRECK, "a local trip in this orbit");
            check(LocalTrips.trip(ship, dest).problem() != null, "with nobody at the controls (nobody who saw it) it is not open");
        } else {
            check(LocalTrips.kind(ship, dest) == null, "never a local trip outside an orbit");
        }
        // too close: a tether, not a trip
        ship.setPos(barrel.getX() + 10.5, barrel.getY() - 1, barrel.getZ() + 0.5);
        check(com.starhaven.ship.Derelicts.trip(ship, w).problem() != null, "within reach: spacewalk instead");
        ship.setPos(barrel.getX() + 60.5, barrel.getY() - 1, barrel.getZ() + 0.5);
        // where it keeps station: free space for the whole hull, a dozen to two dozen blocks from the barrel
        BlockPos spot = com.starhaven.ship.Derelicts.parkSpot(orbit, w, ShipClass.KESTREL, ship, ship.position());
        check(spot != null, "a spot beside the wreck");
        double off = Math.sqrt(Math.pow(spot.getX() - barrel.getX(), 2) + Math.pow(spot.getZ() - barrel.getZ(), 2));
        check(off >= 11 && off <= 27 && Math.abs(spot.getY() - barrel.getY()) <= 1, "beside it: " + off + " blocks, y " + spot.getY());
        check(orbit.noCollision(Docks.footprint(Vec3.atBottomCenterOf(spot), 0, ShipClass.KESTREL, Docks.padHeight(ShipClass.KESTREL))), "nothing in the hull's space");
        check(spot.getX() > barrel.getX(), "on the side the ship comes from");
        // the record survives a save and load (optional data in the space store)
        CompoundTag saved = data.save(new CompoundTag(), server.registryAccess());
        var w2 = SpaceData.load(saved, server.registryAccess()).wreck(w.id);
        check(w2 != null && w2.pos.equals(barrel) && w2.seenBy(seer.getUUID()) && w2.dimension.equals(orbit.dimension()), "saved and loaded");
        // a ship on the ground never takes a wreck code as a local trip
        SkylarkEntity grounded = landedShip(h, null);
        check(LocalTrips.kind(grounded, dest) == null, "not a local trip from the ground");
        ship.discard();
        grounded.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ the migration

    /** A ship an older world saved in Stage 5 manual flight loads setting down, then lands with its fuel and crew space. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, skyAccess = true)
    public void migrationSetsFlyingShipDown(GameTestHelper h) {
        SkylarkEntity ship = landedShip(h, null);
        ship.setFuel(321);
        CompoundTag tag = ship.saveWithoutId(new CompoundTag());
        ship.discard();
        tag.putInt("State", SkylarkEntity.State.FLYING.ordinal());
        tag.putInt(DataVersions.KEY, DataVersions.NO_LOCAL_FLIGHT - 1);
        Vec3 high = h.absoluteVec(new Vec3(4, 9, 4));
        SkylarkEntity old = ModEntities.SKYLARK.create(h.getLevel());
        old.load(tag);
        old.setPos(high);
        h.getLevel().addFreshEntity(old);
        check(old.state() == SkylarkEntity.State.DESCENDING, "retired manual flight loads as a set-down: " + old.state());
        CompoundTag again = old.saveWithoutId(new CompoundTag());
        check(DataVersions.read(again) == DataVersions.CURRENT, "saved at the current data version");
        h.succeedWhen(() -> {
            check(old.state() == SkylarkEntity.State.LANDED, "landed: " + old.state());
            check(Math.abs(old.getY() - h.absoluteVec(new Vec3(0, 1, 0)).y) < 0.01, "on the floor: " + old.getY());
            check(old.fuel() == 321, "no fuel lost or made: " + old.fuel());
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40, skyAccess = true)
    public void phasesForTheArtist(GameTestHelper h) {
        SkylarkEntity ship = landedShip(h, null);
        check(ship.flightPhase() == SkylarkEntity.FlightPhase.PARKED || ship.flightPhase() == SkylarkEntity.FlightPhase.TOUCHDOWN, "parked");
        check(SkylarkEntity.FlightPhase.values().length == 9, "nine phases (a contract with the ship assets)");
        check(SkylarkEntity.State.values().length == 8 && SkylarkEntity.State.MANEUVER.ordinal() == 7, "states appended only (saved ordinals)");
        check(DataVersions.CURRENT >= DataVersions.NO_LOCAL_FLIGHT, "data version 7 or later");
        h.succeed();
    }
}

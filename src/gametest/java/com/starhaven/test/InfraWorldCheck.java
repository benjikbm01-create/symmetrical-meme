package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.discovery.Discoveries;
import com.starhaven.infra.FusionReactor;
import com.starhaven.infra.HubConsole;
import com.starhaven.infra.Hubs;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraData;
import com.starhaven.infra.InfraItems;
import com.starhaven.infra.ProjectConsole;
import com.starhaven.infra.Projects;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.space.Destination;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.Stations;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stage 6I real-world check on a dedicated server ({@code ./gradlew runInfraCheck}, fresh world in build/infracheck,
 * port 25750). In Earth orbit it founds a station with an Orbital Station Kit's own code, builds a hub around a Hub
 * Console (fuel and oxygen tanks, cargo, seats, the station's dock), a Fusion Reactor cooled by ice beside two
 * battery banks, and commissions a real Odyssey (interior and all) elsewhere in the orbit; then the Odyssey finishes a
 * journey into that orbit through the real arrival code and must moor at the hub. The hub's service then tops it up
 * from the station's tanks and grid (conserved), the mooring hop is tried, and the station's chunks are released so
 * the reactor and the service pause unloaded and resume without catching up. On Mercury a Gravitational Observatory
 * runs out its last 100 ticks with nobody near and teaches its result to a later visitor. Writes
 * build/infracheck/infra-report.txt and stops (exit code 0 only if every check passed); the world stays for the client
 * screenshots (runInfraShots).
 */
public final class InfraWorldCheck implements ModInitializer {

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot, visitor;
    private int phase = -1, waited;
    private long t0;
    private ServerLevel orbit, mercury;
    private BlockPos centre, hubPos, reactorPos, bankA, bankB, projectPos;
    private final List<BlockPos> fuelTanks = new ArrayList<>(), airTanks = new ArrayList<>();
    private final List<ChunkPos> stationChunks = new ArrayList<>();
    private VesselRecord ship;
    private long fuel0, air0, shipFuel0, shipAir0, shipEnergy0, produced0, lastSeen, unloadedAt = -1;
    private int fuelAtUnload, energyAtUnload, airAtUnload;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.infracheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                orbit = s.getLevel(Planets.EARTH_ORBIT_KEY);
                mercury = s.getLevel(Planets.MERCURY_KEY);
                CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "infra-pilot"), false);
                pilot = new ServerPlayer(s, orbit, cookie.gameProfile(), ClientInformation.createDefault());
                Connection connection = new Connection(PacketFlow.SERVERBOUND);
                new EmbeddedChannel(connection);
                s.getPlayerList().placeNewPlayer(connection, pilot, cookie);
                pilot.setGameMode(GameType.CREATIVE);
                station();
                project();
                phase = 0;
            } catch (Throwable t) {
                Starhaven.LOG.error("[infra-check] setup crashed", t);
                check(false, "setup without an exception: " + t);
                finish();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (pilot == null || phase < 0) return;
            pilot.serverLevel().getChunkSource().move(pilot);
            if (visitor != null) visitor.serverLevel().getChunkSource().move(visitor);
            if (pilot.isChangingDimension()) pilot.hasChangedDimension();
            pilot.getAbilities().flying = true;
            pilot.setDeltaMovement(0, 0, 0);
            try {
                step();
            } catch (Throwable t) {
                Starhaven.LOG.error("[infra-check] crashed in phase " + phase, t);
                check(false, "phase " + phase + " without an exception: " + t);
                finish();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ setup

    private void station() {
        Stations.found(orbit, Planets.EARTH_ORBIT, "Meridian Station");
        Station st = null;
        for (Station x : SpaceData.get(server).stations()) if (x.name.equals("Meridian Station")) st = x;
        centre = st.centre;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            ChunkPos cp = new ChunkPos((centre.getX() >> 4) + dx, (centre.getZ() >> 4) + dz);
            orbit.setChunkForced(cp.x, cp.z, true);
            stationChunks.add(cp);
        }
        BlockPos base = centre.above();
        hubPos = base.offset(0, 0, 6);
        bankA = hubPos.west();
        bankB = hubPos.east();
        reactorPos = bankB.east();
        orbit.setBlockAndUpdate(hubPos, InfraBlocks.HUB_CONSOLE.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        ((HubConsole) orbit.getBlockEntity(hubPos)).placedBy(pilot);
        orbit.setBlockAndUpdate(bankA, ModBlocks.BATTERY_BANK.defaultBlockState());
        orbit.setBlockAndUpdate(bankB, ModBlocks.BATTERY_BANK.defaultBlockState());
        orbit.setBlockAndUpdate(reactorPos, InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        orbit.setBlockAndUpdate(reactorPos.east(), Blocks.PACKED_ICE.defaultBlockState());
        orbit.setBlockAndUpdate(reactorPos.above(), Blocks.BLUE_ICE.defaultBlockState());
        orbit.setBlockAndUpdate(reactorPos.north(), Blocks.PACKED_ICE.defaultBlockState());
        ((FusionReactor) orbit.getBlockEntity(reactorPos)).setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 6));
        for (int i = 0; i < 2; i++) {
            BlockPos f = base.offset(-3 - i, 0, 4), a = base.offset(3 + i, 0, 4);
            orbit.setBlockAndUpdate(f, ModBlocks.FUEL_STORAGE_TANK.defaultBlockState());
            orbit.setBlockAndUpdate(a, ModBlocks.OXYGEN_STORAGE_TANK.defaultBlockState());
            ((FuelTankBlockEntity) orbit.getBlockEntity(f)).add(2_000);
            ((OxygenStorageBlockEntity) orbit.getBlockEntity(a)).o2Put(4_000);
            fuelTanks.add(f);
            airTanks.add(a);
        }
        for (int i = 0; i < 3; i++) {
            orbit.setBlockAndUpdate(base.offset(-6, 0, -1 + i), i < 2 ? Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST)
                : Blocks.BARREL.defaultBlockState());
        }
        orbit.setBlockAndUpdate(base.offset(5, 0, -1), ModBlocks.TABLE.defaultBlockState());
        for (BlockPos p : List.of(base.offset(4, 0, -1), base.offset(6, 0, -1), base.offset(5, 0, -2), base.offset(5, 0, 0))) {
            orbit.setBlockAndUpdate(p, ModBlocks.CHAIR.defaultBlockState());
        }
        pilot.teleportTo(orbit, hubPos.getX() + 0.5, hubPos.getY() + 2, hubPos.getZ() - 3.5, 180, 20);
        // a real Odyssey, commissioned elsewhere in this orbit (its interior is built in the interiors dimension)
        Vec3 lane = Odysseys.findParking(orbit, new Vec3(centre.getX() + 900.5, Odysseys.PARK_Y, centre.getZ() + 900.5), 0, null);
        ship = Odysseys.create(server, orbit, lane, 0, "Venture", pilot.getUUID(), "infra-pilot");
        ship.fuel = 1_000;
        ship.oxygen = 10_000;
        report.add("station '" + st.name + "' at " + centre + "; hub console " + hubPos + " facing south; reactor " + reactorPos
            + "; Odyssey 'Venture' commissioned at " + BlockPos.containing(lane));
    }

    private void project() {
        int x = 40, z = 40;
        mercury.setChunkForced(x >> 4, z >> 4, true);
        int y = mercury.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        projectPos = new BlockPos(x, y, z);
        mercury.setBlockAndUpdate(projectPos, InfraBlocks.PROJECT_CONSOLE.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        mercury.setBlockAndUpdate(projectPos.east(), ModBlocks.BATTERY_BANK.defaultBlockState());
        ((BatteryBlockEntity) mercury.getBlockEntity(projectPos.east())).setStored(BatteryBlockEntity.BANK_CAPACITY);
        ProjectConsole pc = (ProjectConsole) mercury.getBlockEntity(projectPos);
        pc.begin(pilot, Projects.GRAVITY);
        check(pc.project() != null, "Mercury accepts the Gravitational Observatory");
        for (int i = 0; i < 3; i++) pc.deliver(pilot);    // the pilot is in creative: each stage is delivered whole
        check(pc.running(), "every stage delivered: the run begins (" + pc.status() + ")");
        Projects.Project p = Projects.of(Projects.GRAVITY);
        pc.setProgressForTest(p.scaledTicks() - 100);
        report.add("project console on Mercury at " + projectPos + " (surface y " + y + "), last 100 ticks of the run left");
    }

    // ------------------------------------------------------------------ the steps

    private HubConsole hub() {
        return (HubConsole) orbit.getBlockEntity(hubPos);
    }

    private FusionReactor reactor() {
        return orbit.getBlockEntity(reactorPos) instanceof FusionReactor r ? r : null;
    }

    private long tankFuel() {
        long n = 0;
        for (BlockPos p : fuelTanks) n += ((FuelTankBlockEntity) orbit.getBlockEntity(p)).fuel();
        return n;
    }

    private long tankAir() {
        long n = 0;
        for (BlockPos p : airTanks) n += ((OxygenStorageBlockEntity) orbit.getBlockEntity(p)).o2Stored();
        return n;
    }

    private long banks() {
        return ((BatteryBlockEntity) orbit.getBlockEntity(bankA)).stored() + ((BatteryBlockEntity) orbit.getBlockEntity(bankB)).stored();
    }

    private void next() {
        phase++;
        waited = 0;
    }

    private void step() {
        waited++;
        switch (phase) {
            case 0 -> {       // the Odyssey finishes a crossing from lunar orbit into Earth orbit
                if (waited < 40 || !ship.interiorBuilt && waited < 2400) return;
                check(ship.interiorBuilt, "the Odyssey's interior was built (" + waited + " ticks)");
                hub().refresh(orbit, true);
                InfraData.Hub h = hub().hub();
                check(h != null && hub().facilities().mooringClear(), "hub registered, mooring clear: " + hub().facilities());
                ship.state = VesselRecord.State.TRANSIT;
                ship.transitFrom = "lunar_orbit";
                ship.destination = Destination.surface(Planets.EARTH_ORBIT);
                ship.transitTicks = 1;
                ship.stateTicks = 1;
                report.add("Venture: crossing ends now (arrival through Odysseys.arrive)");
                next();
            }
            case 1 -> {
                if (ship.state != VesselRecord.State.LANDED && waited < 600) return;
                InfraData.Hub h = hub().hub();
                check(ship.state == VesselRecord.State.LANDED, "the Odyssey arrived and settled (" + waited + " ticks)");
                check(ship.ground.distanceTo(h.mooring()) < 0.01, "it moored at the hub: " + ship.ground + " vs " + h.mooring());
                check(Hubs.moored(server, h) == ship && Math.abs(ship.yaw - h.mooringYaw()) < 0.01, "the hub sees it moored, lying alongside");
                hub().setService(true);
                fuel0 = tankFuel();
                air0 = tankAir();
                shipFuel0 = ship.fuel;
                shipAir0 = ship.oxygen;
                shipEnergy0 = ship.energy;
                produced0 = reactor().produced() - banks();
                report.add(String.format("service on: tanks %d fuel / %d O2; ship %d fuel, %d O2, %d E; reactor produced %d E so far",
                    fuel0, air0, shipFuel0, shipAir0, shipEnergy0, reactor().produced()));
                next();
            }
            case 2 -> {
                if (waited < 400) return;
                hub().refresh(orbit, true);
                long movedFuel = ship.fuel - shipFuel0, movedAir = ship.oxygen - shipAir0, gotEnergy = ship.energy - shipEnergy0;
                check(movedFuel > 0 && movedFuel == fuel0 - tankFuel(), "fuel moved from the station's tanks, conserved: +" + movedFuel
                    + " ship, -" + (fuel0 - tankFuel()) + " tanks");
                check(movedFuel <= 50L * 21, "at most 50 fuel a second: " + movedFuel + " in 20 s");
                check(movedAir > 0 && movedAir == air0 - tankAir(), "air moved from the station's tanks, conserved: +" + movedAir);
                long made = reactor().produced() - produced0;
                long balance = made - gotEnergy - banks();
                report.add(String.format("20 s of service: +%d fuel, +%d O2, +%d E into the ship; the reactor made %d E, the banks hold %d E (balance %d)",
                    movedFuel, movedAir, gotEnergy, made, banks(), balance));
                check(gotEnergy > 0 && Math.abs(balance) <= FusionReactor.MAX_OUTPUT, "energy conserved: reactor output = ship + banks (balance " + balance + ")");
                check(reactor().status().equals("running") && reactor().lastOutput() > 0, "the reactor follows the service's load: " + reactor().lastOutput() + " E/t");
                check(hub().hub().recognised && hub().status().equals("recognised"), "a recognised transportation hub: " + hub().facilities());
                ProjectConsole pc = (ProjectConsole) mercury.getBlockEntity(projectPos);
                check(pc.complete(), "the Gravitational Observatory finished its run on Mercury (" + pc.status() + ")");
                check(Discoveries.knows(pilot, Projects.GRAVITY_REWARD), "its starter learned the result at completion, though far away");
                // the mooring hop: take the ship away, then bring it back from the console
                Odysseys.relocate(orbit, ship, new Vec3(centre.getX() + 900.5, Odysseys.PARK_Y, centre.getZ() + 1300.5), 0);
                int before = ship.fuel;
                var why = Hubs.moor(pilot, orbit, hub().hub(), ship);
                check(why == null && Hubs.moored(server, hub().hub()) == ship && ship.fuel == before - Hubs.MOOR_FUEL,
                    "the mooring hop from the console (" + (why == null ? "ok" : why.getString()) + ", " + (before - ship.fuel) + " fuel)");
                next();
            }
            case 3 -> {       // release the station: everything there must pause
                if (waited == 1) {
                    for (ChunkPos cp : stationChunks) orbit.setChunkForced(cp.x, cp.z, false);
                    pilot.teleportTo(mercury, projectPos.getX() + 0.5, projectPos.getY() + 30, projectPos.getZ() + 60.5, 180, 10);
                    // a second player who was nowhere near at completion visits the finished observatory
                    CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "infra-visitor"), false);
                    visitor = new ServerPlayer(server, mercury, cookie.gameProfile(), ClientInformation.createDefault());
                    Connection connection = new Connection(PacketFlow.SERVERBOUND);
                    new EmbeddedChannel(connection);
                    server.getPlayerList().placeNewPlayer(connection, visitor, cookie);
                    visitor.setGameMode(GameType.CREATIVE);
                    visitor.teleportTo(mercury, projectPos.getX() + 0.5, projectPos.getY() + 1, projectPos.getZ() + 3.5, 180, 10);
                }
                // read the reactor only through a chunk that is already in memory (reading through the level would
                // load it again and keep it loaded)
                var chunk = orbit.getChunkSource().getChunkNow(reactorPos.getX() >> 4, reactorPos.getZ() >> 4);
                if (chunk != null) {
                    if (chunk.getBlockEntity(reactorPos) instanceof FusionReactor r) lastSeen = r.produced();
                    fuelAtUnload = ship.fuel;
                    energyAtUnload = ship.energy;
                    airAtUnload = ship.oxygen;
                    if (waited < 2400) return;
                }
                check(chunk == null, "the station's chunks unloaded (" + waited + " ticks after release)");
                unloadedAt = orbit.getGameTime();
                next();
            }
            case 4 -> {
                if (waited < 300) return;
                check(ship.fuel == fuelAtUnload && ship.energy == energyAtUnload && ship.oxygen == airAtUnload,
                    "15 s with the station unloaded: no service (" + ship.fuel + " fuel, " + ship.energy + " E)");
                check(Discoveries.knows(visitor, Projects.GRAVITY_REWARD), "a visitor to the finished observatory learned its result");
                check(orbit.getChunkSource().getChunkNow(reactorPos.getX() >> 4, reactorPos.getZ() >> 4) == null, "still unloaded after 15 s");
                for (ChunkPos cp : stationChunks) orbit.setChunkForced(cp.x, cp.z, true);
                next();
            }
            case 5 -> {
                if (waited < 3) return;
                FusionReactor r = reactor();
                long diff = r == null ? -1 : r.produced() - lastSeen;
                // lastSeen is the last value read before the unload; the reactor may have ticked once more before its
                // chunk was saved. 15 s unloaded at the service's 100 E/t would have been 30,000 E: anything up to one
                // tick of output means no catch-up.
                check(r != null && diff >= 0 && diff <= FusionReactor.MAX_OUTPUT,
                    "the reactor came back as it was saved (no catch-up for 15 s unloaded): " + (r == null ? "-" : r.produced()) + " vs " + lastSeen);
                next();
            }
            case 6 -> {
                if (waited < 100) return;
                check(reactor().produced() > lastSeen, "the reactor resumed: " + reactor().produced());
                check(ship.fuel > fuelAtUnload || tankFuel() == 0, "the service resumed: " + ship.fuel);
                report.add(String.format("reactor: %d pellets used, %d E made, %s left", reactor().pelletsUsed(), reactor().produced(), reactor().fuel()));
                finish();
            }
            default -> { }
        }
    }

    private void finish() {
        phase = 99;
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("infra-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[infra-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[infra-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "infra-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.getPlayerList().remove(pilot);
        if (visitor != null) server.getPlayerList().remove(visitor);
        visitor = null;
        pilot = null;
        server.halt(false);
    }
}

package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.crew.Crews;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.machine.LockerBlockEntity;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 6I: orbital transportation hubs. A Hub Console on a player-built station makes the station a recognised hub:
 * a flagship mooring point beside it (an arriving Odyssey whose owner may use the hub parks there instead of in its
 * own lane), service of a moored Odyssey from the station's own Fuel Storage Tanks, Oxygen Storage Tanks and power
 * grid (moved, never made), and a checklist of the facilities a crew needs to change ships and stage expeditions there
 * (fuel depot, air store, cargo preparation, a meeting area, shuttle docks). People carry supplies themselves: a hub
 * moves nothing anywhere by itself, and works only while the station is loaded.
 */
public final class Hubs {

    /** A moored Odyssey lies this far out from the console's front, alongside the station (like the Flagship Yard). */
    public static final int MOOR_DISTANCE = 40;
    /** Stations within this many blocks (horizontally) of the console can host it. */
    public static final int STATION_RANGE = 96;
    /** Tanks this close serve the hub (as a Docking Port's tanks); cargo and seats count within the larger box. */
    public static final int TANK_RANGE = 8, AREA_RANGE = 12, AREA_HEIGHT = 6;
    /** Service rates into a moored Odyssey: per second for fuel and air, per tick for energy from the grid. */
    public static final int FUEL_PER_SECOND = 50, OXYGEN_PER_SECOND = 300, ENERGY_PER_TICK = 100;
    /** A short station-keeping hop to the mooring from elsewhere in the same orbit costs this much of the ship's fuel. */
    public static final int MOOR_FUEL = 25;
    /** What a recognised hub needs: cargo preparation (slots in chests, barrels, lockers) and a meeting area (seats). */
    public static final int CARGO_SLOTS = 54, SEATS = 4;

    /**
     * GameTests run in the Overworld, which has no stations. A test registers its console's absolute position here
     * with a stand-in station id, exactly as the Deep-Space Observatory's test sites stand in for an orbit.
     */
    public static final Map<BlockPos, Integer> TEST_SITES = new ConcurrentHashMap<>();

    /** Station id codes from {@link #stationFor}. */
    public static final int NOT_ORBIT = -2, NO_STATION = -1;

    private Hubs() {}

    public static Vec3 mooringPoint(BlockPos pos, Direction f) {
        return new Vec3(pos.getX() + 0.5 + f.getStepX() * MOOR_DISTANCE, pos.getY() - 6, pos.getZ() + 0.5 + f.getStepZ() * MOOR_DISTANCE);
    }

    /** The station a console at {@code pos} serves: its id, {@link #NOT_ORBIT} or {@link #NO_STATION}. */
    public static int stationFor(ServerLevel level, BlockPos pos) {
        Integer test = TEST_SITES.get(pos);
        if (test != null) return test;
        Planet p = Planets.of(level.dimension()).orElse(null);
        if (p == null || !p.orbit()) return NOT_ORBIT;
        Station s = SpaceData.get(level.getServer()).nearestStation(p.id(), pos);
        if (s == null) return NO_STATION;
        int dx = s.centre.getX() - pos.getX(), dz = s.centre.getZ() - pos.getZ();
        return dx * dx + dz * dz <= STATION_RANGE * STATION_RANGE ? s.id : NO_STATION;
    }

    public static String stationName(MinecraftServer server, InfraData.Hub hub) {
        Station s = hub.station >= 0 ? SpaceData.get(server).station(hub.station) : null;
        return s == null ? hub.name : s.name;
    }

    // ------------------------------------------------------------------ facilities

    /** What a hub has around its console (counted every few seconds while loaded). */
    public record Facilities(int fuelTanks, int fuel, int oxygenTanks, int oxygen, int cargoSlots, int seats, int shuttleDocks,
                             boolean mooringClear) {
        public boolean depot() { return fuelTanks > 0; }
        public boolean airStore() { return oxygenTanks > 0; }
        public boolean cargo() { return cargoSlots >= CARGO_SLOTS; }
        public boolean meeting() { return seats >= SEATS; }
        public boolean docks() { return shuttleDocks > 0; }

        /** Every facility: the hub shows on the bridge and the route planner as a full transportation hub. */
        public boolean recognised() {
            return mooringClear && depot() && airStore() && cargo() && meeting() && docks();
        }
    }

    public static Facilities scan(ServerLevel level, BlockPos pos, Direction facing, int station, @Nullable VesselRecord moored) {
        return scan(level, pos, facing, station, moored, null);
    }

    /** As {@link #scan}, with the mooring's clearance already known ({@code knownClear}, null = check it now). */
    public static Facilities scan(ServerLevel level, BlockPos pos, Direction facing, int station, @Nullable VesselRecord moored,
                                  @Nullable Boolean knownClear) {
        List<FuelTankBlockEntity> tanks = Docks.tanks(level, pos);
        List<OxygenStorageBlockEntity> air = airTanks(level, pos);
        int fuel = Docks.fuelIn(tanks), oxygen = 0;
        for (OxygenStorageBlockEntity t : air) oxygen += t.o2Stored();
        int cargo = 0, seats = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-AREA_RANGE, -AREA_HEIGHT, -AREA_RANGE), pos.offset(AREA_RANGE, AREA_HEIGHT, AREA_RANGE))) {
            if (!level.isLoaded(p)) continue;
            if (level.getBlockState(p).is(InfraContent.HUB_SEATS)) seats++;
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof RandomizableContainerBlockEntity || be instanceof LockerBlockEntity) {
                cargo += ((net.minecraft.world.Container) be).getContainerSize();
            }
        }
        int docks = 0;
        if (station >= 0) {
            for (Dock d : SpaceData.get(level.getServer()).docksOf(station)) if (d.vessel < 0) docks++;
        } else {
            for (Dock d : SpaceData.get(level.getServer()).docks()) {
                if (d.vessel < 0 && d.dimension.equals(level.dimension()) && d.pos.distManhattan(pos) <= 2 * AREA_RANGE) docks++;
            }
        }
        Vec3 at = mooringPoint(pos, facing);
        boolean clear = moored != null || (knownClear != null ? knownClear : Odysseys.clear(level, at, facing.getClockWise().toYRot(), null));
        return new Facilities(tanks.size(), fuel, air.size(), oxygen, cargo, seats, docks, clear);
    }

    public static List<OxygenStorageBlockEntity> airTanks(Level level, BlockPos pos) {
        List<OxygenStorageBlockEntity> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-TANK_RANGE, -3, -TANK_RANGE), pos.offset(TANK_RANGE, 3, TANK_RANGE))) {
            if (level.getBlockEntity(p) instanceof OxygenStorageBlockEntity t) out.add(t);
        }
        return out;
    }

    // ------------------------------------------------------------------ who may moor, who is moored

    /** Whether a ship owned by {@code owner} may moor at (and be serviced by) this hub. */
    public static boolean allows(MinecraftServer server, InfraData.Hub hub, @Nullable UUID owner) {
        if (hub.open || hub.owner == null) return true;
        return owner != null && (owner.equals(hub.owner) || Crews.get(server).sameCrew(owner, hub.owner));
    }

    /** The Odyssey lying at this hub's mooring right now, or null. */
    @Nullable
    public static VesselRecord moored(MinecraftServer server, InfraData.Hub hub) {
        Vec3 at = hub.mooring();
        for (VesselRecord v : SpaceData.get(server).vessels()) {
            if (v.shipClass == ShipClass.ODYSSEY && v.state == VesselRecord.State.LANDED && v.dimension.equals(hub.dimension)
                && v.ground.distanceToSqr(at) < 4) return v;
        }
        return null;
    }

    /** The hub an Odyssey is moored at, or null. */
    @Nullable
    public static InfraData.Hub mooredAt(MinecraftServer server, VesselRecord v) {
        if (v.state != VesselRecord.State.LANDED) return null;
        for (InfraData.Hub h : InfraData.get(server).hubs()) {
            if (h.dimension.equals(v.dimension) && v.ground.distanceToSqr(h.mooring()) < 4) return h;
        }
        return null;
    }

    /** Hubs in an orbit that a ship of this owner may use, its own crew's first. */
    public static List<InfraData.Hub> usable(MinecraftServer server, ResourceKey<Level> dimension, @Nullable UUID owner) {
        List<InfraData.Hub> own = new ArrayList<>(), other = new ArrayList<>();
        for (InfraData.Hub h : InfraData.get(server).hubs()) {
            if (!h.dimension.equals(dimension) || !allows(server, h, owner)) continue;
            boolean mine = owner != null && h.owner != null && (owner.equals(h.owner) || Crews.get(server).sameCrew(owner, h.owner));
            (mine ? own : other).add(h);
        }
        own.addAll(other);
        return own;
    }

    public record Mooring(InfraData.Hub hub, Vec3 at, float yaw) {}

    /**
     * Where an Odyssey arriving in {@code level} moors: the first usable hub there whose mooring is clear (its own
     * crew's hubs first), or null (it then parks in its own lane as before). Loads the chunks it checks.
     */
    @Nullable
    public static Mooring mooringFor(MinecraftServer server, VesselRecord v, ServerLevel level) {
        for (InfraData.Hub h : usable(server, level.dimension(), v.owner)) {
            Vec3 at = h.mooring();
            if (moored(server, h) == null && Odysseys.clear(level, at, h.mooringYaw(), v)) return new Mooring(h, at, h.mooringYaw());
        }
        return null;
    }

    // ------------------------------------------------------------------ navigation text

    /** For the bridge's destination list and the departure check: "moors at Hub X (Station)", or null. */
    @Nullable
    public static Component routeNote(MinecraftServer server, @Nullable UUID owner, Planet orbit) {
        List<InfraData.Hub> hubs = usable(server, orbit.dimension(), owner);
        if (hubs.isEmpty()) return null;
        InfraData.Hub h = hubs.get(0);
        return Component.translatable(h.recognised ? "infra.starhaven.route_hub" : "infra.starhaven.route_mooring", h.name,
            String.format("%,d", h.fuelSeen), String.format("%,d", h.oxygenSeen));
    }

    /** For the route planner: hubs at a place that hold fuel the player's ship may take (as last seen). */
    public static List<Component> refuel(ServerPlayer player, Planet p) {
        List<Component> out = new ArrayList<>();
        for (InfraData.Hub h : InfraData.get(player.server).hubs()) {
            if (!h.dimension.equals(p.dimension()) || h.fuelSeen <= 0 || !allows(player.server, h, player.getUUID())) continue;
            out.add(Component.translatable("infra.starhaven.plan_hub", h.name, String.format("%,d", h.fuelSeen), String.format("%,d", h.oxygenSeen)));
        }
        return out;
    }

    // ------------------------------------------------------------------ service

    /**
     * One second of service into a moored Odyssey from the station's tanks beside the console: up to
     * {@link #FUEL_PER_SECOND} fuel and {@link #OXYGEN_PER_SECOND} O₂, never more than the ship has room for. What
     * leaves the tanks arrives in the record (conserved). Returns {fuel, oxygen} moved.
     */
    public static int[] serviceSecond(ServerLevel level, BlockPos pos, VesselRecord v) {
        int fuelRoom = Math.max(0, v.stats().fuelCapacity() - v.fuel);
        int fuel = Docks.drain(Docks.tanks(level, pos), Math.min(FUEL_PER_SECOND, fuelRoom));
        v.fuel += fuel;
        int airRoom = Math.max(0, v.oxygenCapacity() - v.oxygen), air = 0;
        for (OxygenStorageBlockEntity t : airTanks(level, pos)) {
            int want = Math.min(OXYGEN_PER_SECOND - air, airRoom - air);
            if (want <= 0) break;
            air += t.o2Take(want);
        }
        v.oxygen += air;
        if (fuel + air > 0) SpaceData.get(level.getServer()).touch();
        return new int[]{fuel, air};
    }

    /**
     * Brings an Odyssey parked elsewhere in the same orbit to this hub's mooring: a short station-keeping hop inside one
     * orbit (never a journey), for {@link #MOOR_FUEL} fuel. Owner, captain or pilot only. Null on success.
     */
    @Nullable
    public static Component moor(ServerPlayer player, ServerLevel level, InfraData.Hub hub, VesselRecord v) {
        if (!Odysseys.role(v, player.getUUID()).canFly()) return Component.translatable("odyssey.starhaven.pilots_only");
        if (v.state != VesselRecord.State.LANDED) return Component.translatable("cockpit.starhaven.in_flight");
        if (!v.dimension.equals(level.dimension())) return Component.translatable("infra.starhaven.moor_elsewhere", v.name);
        if (!allows(level.getServer(), hub, v.owner)) return Component.translatable("infra.starhaven.hub_crew_only");
        if (moored(level.getServer(), hub) != null) return Component.translatable("infra.starhaven.moor_taken");
        if (v.fuel < MOOR_FUEL) return Component.translatable("infra.starhaven.moor_fuel", MOOR_FUEL);
        if (!Odysseys.clear(level, hub.mooring(), hub.mooringYaw(), v)) return Component.translatable("infra.starhaven.moor_blocked");
        v.fuel -= MOOR_FUEL;
        Odysseys.relocate(level, v, hub.mooring(), hub.mooringYaw());
        Starhaven.LOG.info("[hub] '{}' moored at hub '{}' ({}) by {}", v.name, hub.name, hub.pos, player.getGameProfile().getName());
        return null;
    }
}

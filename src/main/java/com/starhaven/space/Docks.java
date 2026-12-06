package com.starhaven.space;

import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.ship.SkylarkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Geometry and services of docking ports: where ships park, whether the pad is free, connected fuel tanks. */
public final class Docks {

    /** Fuel Storage Tanks this close to a docking port are connected to it. */
    public static final int TANK_RANGE = 8;

    private Docks() {}

    /** Bottom centre of a ship of {@code ship} parked at the dock. */
    public static Vec3 park(BlockPos port, Direction facing, ShipClass ship) {
        double d = ship.padDistance();
        return new Vec3(port.getX() + 0.5 + facing.getStepX() * d, port.getY(), port.getZ() + 0.5 + facing.getStepZ() * d);
    }

    /** Parked ships lie alongside the port, their boarding (port) side towards it. */
    public static float parkYaw(Direction facing) {
        Direction nose = facing.getOpposite().getClockWise();
        return nose.toYRot();
    }

    /** Footprint of a ship standing at {@code at} with nose along {@code yaw}. */
    public static AABB footprint(Vec3 at, float yaw, ShipClass ship, double height) {
        Direction nose = Direction.fromYRot(yaw);
        // A hair smaller than the ship, so two pads that share an edge do not count as overlapping.
        double halfAlong = ship.length / 2.0 - 0.05, halfAcross = ship.width / 2.0 - 0.05;
        double hx = nose.getAxis() == Direction.Axis.X ? halfAlong : halfAcross;
        double hz = nose.getAxis() == Direction.Axis.Z ? halfAlong : halfAcross;
        return new AABB(at.x - hx, at.y + 0.05, at.z - hz, at.x + hx, at.y + height, at.z + hz);
    }

    /** Whether a ship of this class fits on the pad (no blocks, no other spacecraft in the way). */
    public static boolean padClear(ServerLevel level, Dock dock, ShipClass ship, Entity ignore) {
        Vec3 at = park(dock.pos, dock.facing, ship);
        AABB box = footprint(at, parkYaw(dock.facing), ship, ship == ShipClass.WAYFARER ? 5 : ship == ShipClass.CONDOR ? 4 : 3);
        level.getChunk(BlockPos.containing(at));
        if (!level.noCollision(box)) return false;
        for (Entity e : level.getEntities(ignore, box)) {
            if (e instanceof SkylarkEntity || e instanceof WayfarerEntity) return false;
        }
        return true;
    }

    /** Height of the clear space a ship of this class needs on a pad. */
    public static double padHeight(ShipClass ship) {
        return ship == ShipClass.WAYFARER ? 5 : ship == ShipClass.CONDOR ? 4 : 3;
    }

    /**
     * Stage 7K: why a ship of this class cannot set down on the pad now, or null: blocks in its footprint (the pad is
     * too small or obstructed for it), another spacecraft on it, or, on a planet, a roof over it (automated landings come
     * straight down from above). Loads the pad's chunk.
     */
    @org.jetbrains.annotations.Nullable
    public static net.minecraft.network.chat.Component padProblem(ServerLevel level, Dock dock, ShipClass ship, @org.jetbrains.annotations.Nullable Entity ignore) {
        Vec3 at = park(dock.pos, dock.facing, ship);
        AABB box = footprint(at, parkYaw(dock.facing), ship, padHeight(ship));
        level.getChunk(BlockPos.containing(at));
        if (!level.noCollision(box)) return net.minecraft.network.chat.Component.translatable("trip.starhaven.pad_obstructed", ship.displayName());
        for (Entity e : level.getEntities(ignore, box)) {
            if (e instanceof SkylarkEntity || e instanceof WayfarerEntity) return net.minecraft.network.chat.Component.translatable("nav.starhaven.pad_busy");
        }
        if (!com.starhaven.world.Planets.isInterior(level) && !com.starhaven.world.Planets.isOrbit(level)
            && !skyClear(level, at, parkYaw(dock.facing), ship)) {
            return net.minecraft.network.chat.Component.translatable("trip.starhaven.pad_roofed");
        }
        return null;
    }

    /**
     * Stage 7K: why this pad cannot be established as a landing-pad destination, or null. It must be on a planet's
     * surface, and a Skylark's footprint on it must be clear of blocks with open sky above (an automated descent comes
     * straight down). A ship standing on it is fine.
     */
    @org.jetbrains.annotations.Nullable
    public static net.minecraft.network.chat.Component establishProblem(ServerLevel level, Dock dock) {
        if (dock.vessel >= 0 || dock.station >= 0 || com.starhaven.world.Planets.isInterior(level) || com.starhaven.world.Planets.isOrbit(level)
            || com.starhaven.world.Planets.of(level.dimension()).isEmpty()) {
            return net.minecraft.network.chat.Component.translatable("trip.starhaven.establish_surface_only");
        }
        ShipClass c = ShipClass.SKYLARK;
        Vec3 at = park(dock.pos, dock.facing, c);
        if (!level.noCollision(footprint(at, parkYaw(dock.facing), c, padHeight(c)))) {
            return net.minecraft.network.chat.Component.translatable("trip.starhaven.pad_obstructed", c.displayName());
        }
        if (!skyClear(level, at, parkYaw(dock.facing), c)) return net.minecraft.network.chat.Component.translatable("trip.starhaven.pad_roofed");
        return null;
    }

    /** Stage 7K: nothing solid above a ship's footprint at {@code at} (an automated descent comes straight down). */
    public static boolean skyClear(Level level, Vec3 at, float yaw, ShipClass ship) {
        AABB box = footprint(at, yaw, ship, padHeight(ship));
        int top = (int) Math.floor(at.y + padHeight(ship));
        for (double x : new double[]{box.minX + 0.2, (box.minX + box.maxX) / 2, box.maxX - 0.2}) {
            for (double z : new double[]{box.minZ + 0.2, (box.minZ + box.maxZ) / 2, box.maxZ - 0.2}) {
                int h = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                if (h > top) return false;
            }
        }
        return true;
    }

    /** Fuel tanks connected to a port. */
    public static List<FuelTankBlockEntity> tanks(Level level, BlockPos port) {
        List<FuelTankBlockEntity> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(port.offset(-TANK_RANGE, -3, -TANK_RANGE), port.offset(TANK_RANGE, 3, TANK_RANGE))) {
            if (level.getBlockEntity(p) instanceof FuelTankBlockEntity tank) out.add(tank);
        }
        return out;
    }

    public static int fuelIn(List<FuelTankBlockEntity> tanks) {
        int sum = 0;
        for (FuelTankBlockEntity t : tanks) sum += t.fuel();
        return sum;
    }

    /** Moves up to {@code wanted} fuel out of the tanks; returns how much was taken. */
    public static int drain(List<FuelTankBlockEntity> tanks, int wanted) {
        int got = 0;
        for (FuelTankBlockEntity t : tanks) {
            if (got >= wanted) break;
            got += t.take(wanted - got);
        }
        return got;
    }

    /** The shuttle parked at a dock right now, if any (loaded chunks only). */
    public static SkylarkEntity shuttleAt(ServerLevel level, Dock dock) {
        for (ShipClass c : new ShipClass[]{ShipClass.SKYLARK, ShipClass.KESTREL, ShipClass.CONDOR}) {
            Vec3 at = park(dock.pos, dock.facing, c);
            for (SkylarkEntity s : level.getEntitiesOfClass(SkylarkEntity.class, new AABB(at, at).inflate(1.5, 2, 1.5))) {
                if (s.state() == SkylarkEntity.State.LANDED) return s;
            }
        }
        return null;
    }

    /** The nearest landed shuttle within {@code radius} blocks of the pad that is not standing on it, or null. */
    @org.jetbrains.annotations.Nullable
    public static SkylarkEntity shuttleNear(ServerLevel level, Dock dock, int radius) {
        SkylarkEntity onPad = shuttleAt(level, dock), best = null;
        double bestD = Double.MAX_VALUE;
        Vec3 c = Vec3.atCenterOf(dock.pos);
        for (SkylarkEntity s : level.getEntitiesOfClass(SkylarkEntity.class, new AABB(c, c).inflate(radius, 12, radius))) {
            if (s == onPad || s.state() != SkylarkEntity.State.LANDED) continue;
            double dd = s.distanceToSqr(c);
            if (dd < bestD) {
                bestD = dd;
                best = s;
            }
        }
        return best;
    }

    public static VesselRecord vesselAt(ServerLevel level, Dock dock) {
        for (VesselRecord v : SpaceData.get(level.getServer()).vessels()) {
            if (v.dockedAt == dock.id && v.state == VesselRecord.State.LANDED) return v;
        }
        return null;
    }
}

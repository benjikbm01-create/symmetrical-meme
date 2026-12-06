package com.starhaven.ship;

import com.starhaven.space.ShipClass;
import com.starhaven.space.WayfarerEntity;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 7K ground maneuvering: parking a spacecraft, not flying it (docs/STAGE7_AMENDMENT_FLIGHT.md §1). The server
 * moves the ship (the pilot's client only sends which keys are held), so there is never a hand-over of control and no
 * stale position base on any client (the 0.5.1 landing-shake bug cannot come back).
 * <ul>
 *   <li>slower than walking ({@link #SPEED} blocks a tick, about 2.2 m/s; walking is 4.3), turning {@link #TURN} ° a tick;</li>
 *   <li>a hover {@link #HOVER} blocks above the ground under the hull, never more than {@link #MAX_HOVER};</li>
 *   <li>no free vertical movement: the height follows the ground, which may rise or fall by a step at a time but not
 *       by a cliff ({@link #STEP_UP} up, {@link #STEP_DOWN} down), and stays within {@link #BAND} of the landing spot;</li>
 *   <li>only within {@link #RADIUS} blocks of the last real landing spot (setting down again does not move it);</li>
 *   <li>collisions with blocks, spacecraft, vehicles and creatures stop the move; water and lava are not ground;</li>
 *   <li>a little fuel: about one unit every four seconds hovering, a little more moving.</li>
 * </ul>
 */
public final class Maneuvering {

    public static final double SPEED = 0.11;
    public static final float TURN = 2.5f;
    public static final double HOVER = 1.4;
    public static final double MAX_HOVER = 3.0;
    public static final double STEP_UP = 1.2;
    public static final double STEP_DOWN = 3.0;
    public static final double BAND = 6.0;
    public static final int RADIUS = 24;
    public static final int MIN_FUEL = 2;
    public static final double HOVER_FUEL_PER_SECOND = 0.25, MOVE_FUEL_PER_SECOND = 0.25;

    /** Why a move was refused (shown on the pilot's HUD). Ordinals are synced: append only. */
    public enum Limit { NONE, RADIUS, CLIFF, DROP, WATER, OBSTACLE, BAND }

    private Maneuvering() {}

    /** The hull's footprint (rotated to {@code yaw}, as an axis-aligned box around it) at {@code at}. */
    public static AABB hull(Vec3 at, float yaw, ShipClass c, double height) {
        double r = yaw * Mth.DEG_TO_RAD;
        double nx = Math.abs(Math.sin(r)), nz = Math.abs(Math.cos(r));
        double halfL = c.length / 2.0 - 0.1, halfW = c.width / 2.0 - 0.1;
        double hx = nx * halfL + nz * halfW, hz = nz * halfL + nx * halfW;
        return new AABB(at.x - hx, at.y + 0.1, at.z - hz, at.x + hx, at.y + height, at.z + hz);
    }

    /** Ground sample points under the hull: the centre and the four corners. */
    static Vec3[] samples(Vec3 at, float yaw, ShipClass c) {
        double r = yaw * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Math.sin(r), 0, Math.cos(r)), side = new Vec3(Math.cos(r), 0, Math.sin(r));
        double l = c.length / 2.0 - 0.4, w = c.width / 2.0 - 0.4;
        return new Vec3[]{at, at.add(fwd.scale(l)).add(side.scale(w)), at.add(fwd.scale(l)).add(side.scale(-w)),
            at.add(fwd.scale(-l)).add(side.scale(w)), at.add(fwd.scale(-l)).add(side.scale(-w))};
    }

    /**
     * Top of the ground under (x, z), looking down from {@code fromY}: the first block with a collision shape within
     * twelve blocks. NaN if a fluid comes first (water and lava are not ground to park over), -inf if there is none.
     */
    public static double groundBelow(Level level, double x, double z, double fromY) {
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(fromY + 1);
        for (int y = top; y > top - 12 && y >= level.getMinBuildHeight(); y--) {
            BlockPos p = new BlockPos(bx, y, bz);
            if (!level.getFluidState(p).isEmpty()) return Double.NaN;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty()) return y + shape.max(net.minecraft.core.Direction.Axis.Y);
            if (level.getBlockState(p).is(com.starhaven.registry.ModBlocks.LIQUID_METHANE)) return Double.NaN;
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** The ground the hull would rest over at {@code at}: {highest, centre}, or null where it is not ground at all. */
    static double[] ground(Level level, Vec3 at, float yaw, ShipClass c, double fromY) {
        double max = Double.NEGATIVE_INFINITY, centre = Double.NEGATIVE_INFINITY;
        Vec3[] pts = samples(at, yaw, c);
        for (int i = 0; i < pts.length; i++) {
            double g = groundBelow(level, pts[i].x, pts[i].z, fromY);
            if (Double.isNaN(g)) return null;
            if (i == 0) centre = g;
            max = Math.max(max, g);
        }
        return new double[]{max, centre};
    }

    /**
     * Whether the ship may stand (hover) at {@code at} with nose {@code yaw}: everything the rules above say. In an orbit
     * there is no ground: only the radius and collisions apply, and the height never changes.
     */
    public static Limit check(SkylarkEntity ship, Vec3 at, float yaw, double[] groundNow, Vec3 anchor) {
        Level level = ship.level();
        ShipClass c = ship.shipClass();
        double dx = at.x - anchor.x, dz = at.z - anchor.z;
        if (dx * dx + dz * dz > RADIUS * RADIUS && dx * dx + dz * dz > horizontalSq(ship.position(), anchor) - 1e-6) return Limit.RADIUS;
        double y = at.y;
        if (!Planets.isOrbit(level)) {
            double[] g = ground(level, at, yaw, c, Math.max(ship.getY(), groundNow == null ? ship.getY() : groundNow[0]) + 0.5);
            if (g == null) return Limit.WATER;
            if (g[0] == Double.NEGATIVE_INFINITY) return Limit.DROP;
            // a corner running into higher ground is a cliff (checked before the hole under the middle)
            if (groundNow != null && g[0] - groundNow[0] > STEP_UP) return Limit.CLIFF;
            if (g[1] < g[0] - 2.5) return Limit.DROP;
            if (groundNow != null && groundNow[0] - g[0] > STEP_DOWN) return Limit.DROP;
            if (Math.abs(g[0] - anchor.y) > BAND) return Limit.BAND;
            y = Math.max(y, g[0] + 0.15);
        }
        AABB box = hull(new Vec3(at.x, y, at.z), yaw, c, ship.getBbHeight());
        if (!level.noCollision(ship, box)) return Limit.OBSTACLE;
        for (Entity e : level.getEntities(ship, box)) {
            if (e.isPassengerOfSameVehicle(ship) || ship.hasPassenger(e) || e.isSpectator()) continue;
            if (e instanceof SkylarkEntity || e instanceof WayfarerEntity || e instanceof com.starhaven.vehicle.VehicleEntity
                || e instanceof LivingEntity) return Limit.OBSTACLE;
        }
        return Limit.NONE;
    }

    private static double horizontalSq(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return dx * dx + dz * dz;
    }
}

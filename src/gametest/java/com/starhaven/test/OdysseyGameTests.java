package com.starhaven.test;

import com.starhaven.odyssey.OdysseyDecor;
import com.starhaven.odyssey.OdysseyInterior;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.odyssey.OdysseyLayout.Anchor;
import com.starhaven.power.PowerGrids;
import com.starhaven.registry.ModBlocks;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Stage 6 (workstream O-art): the Odyssey's interior, built for real in {@code starhaven:vessel_interiors} from the
 * generated design. Checks that the world matches the design block for block, every anchor holds air or its expected
 * block, every room is reachable on foot from the boarding point (lifts count as links), every bay has a clear pad and
 * open space above it (the ordinary ascent works), the berth count, the deck's power grid reaching the machines, and
 * the ticked build (one slice per tick, FITOUT once, interiorBuilt set, nothing rebuilt afterwards).
 */
public class OdysseyGameTests implements FabricGameTest {

    private static void check(boolean ok, String what) {
        if (!ok) throw new GameTestAssertException(what);
    }

    /** The interiors dimension where it exists; the GameTest server has only the test level (an origin far away in it). */
    private static ServerLevel interiors(GameTestHelper h) {
        ServerLevel level = h.getLevel().getServer().getLevel(Planets.INTERIORS_KEY);
        return level != null ? level : h.getLevel();
    }

    private static BlockPos at(BlockPos origin, Anchor a) {
        return origin.offset(a.x(), a.y(), a.z());
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void odysseyInteriorBuildsAsDesigned(GameTestHelper h) {
        ServerLevel level = interiors(h);
        BlockPos origin = new BlockPos(900 * 128, 64, 0);
        check(OdysseyInterior.problems().isEmpty(), "every block state of the design parses: " + OdysseyInterior.problems());
        int[] fitouts = {0};
        BiConsumer<ServerLevel, BlockPos> saved = OdysseyInterior.FITOUT;
        OdysseyInterior.FITOUT = (l, o) -> fitouts[0]++;
        try {
            OdysseyInterior.buildAt(level, origin);
        } finally {
            OdysseyInterior.FITOUT = saved;
        }
        check(fitouts[0] == 1, "FITOUT called once");

        // the world matches the design block for block
        int mismatches = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < OdysseyLayout.W; x++) for (int y = 0; y < OdysseyLayout.H; y++) for (int z = 0; z < OdysseyLayout.L; z++) {
            p.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
            if (level.getBlockState(p) != OdysseyInterior.designed(x, y, z)) mismatches++;
        }
        check(mismatches == 0, mismatches + " blocks differ from the design");

        // anchors: functional ones are air (FITOUT fills them), the rest hold their block
        List<Anchor> air = new java.util.ArrayList<>(List.of(OdysseyLayout.HELM, OdysseyLayout.NAV_TABLE, OdysseyLayout.COMMS,
            OdysseyLayout.ENGINEERING, OdysseyLayout.LIFE_SUPPORT, OdysseyLayout.REACTOR, OdysseyLayout.LAB, OdysseyLayout.MEDICAL,
            OdysseyLayout.BOARDING));
        air.addAll(OdysseyLayout.POWER_TAPS);
        air.addAll(OdysseyLayout.OXYGEN_TAPS);
        OdysseyLayout.BAYS.forEach(b -> air.add(b.port()));
        OdysseyLayout.BERTHS.forEach(b -> air.add(b.plaque()));
        for (Anchor a : air) check(level.getBlockState(at(origin, a)).isAir(), "anchor " + a + " is air");
        expect(level, origin, OdysseyLayout.AIRLOCKS, ModBlocks.VESSEL_HATCH);
        expect(level, origin, OdysseyLayout.DECK_MAPS, OdysseyDecor.DECK_MAP_TERMINAL);
        expect(level, origin, OdysseyLayout.STATUS_DISPLAYS, ModBlocks.STATUS_DISPLAY);
        expect(level, origin, OdysseyLayout.VEHICLE_PADS, ModBlocks.VEHICLE_CHARGING_PAD);
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) {
            check(level.getBlockState(at(origin, b.bunk())).is(ModBlocks.BUNK), "berth " + b.number() + " has its bunk");
            check(level.getBlockState(at(origin, b.locker())).is(ModBlocks.LOCKER), "berth " + b.number() + " has its locker");
        }
        check(OdysseyLayout.BERTHS.size() >= 8 && OdysseyLayout.BERTHS.size() <= 12, "8-12 berths: " + OdysseyLayout.BERTHS.size());
        check(OdysseyLayout.BAYS.size() == 3, "three hangar bays");

        // every room reachable on foot from BOARDING (lifts link the decks)
        Set<Long> seen = walk(level, origin);
        Set<String> lowerRooms = new HashSet<>();
        for (OdysseyLayout.Room r : OdysseyLayout.ROOMS) if (r.deck() == 0) lowerRooms.add(r.id());
        for (OdysseyLayout.Room r : OdysseyLayout.ROOMS) {
            if (r.deck() == 1 && lowerRooms.contains(r.id())) continue; // two-deck rooms: the lower deck counts
            boolean found = false;
            for (long l : seen) {
                BlockPos c = BlockPos.of(l);
                int lx = c.getX() - origin.getX(), ly = c.getY() - origin.getY(), lz = c.getZ() - origin.getZ();
                int deck = ly > OdysseyLayout.DECK_FLOOR_Y[1] ? 1 : 0;
                if (deck == r.deck() && lx >= r.x0() && lx <= r.x1() && lz >= r.z0() && lz <= r.z1()) {
                    found = true;
                    break;
                }
            }
            check(found, "room " + r.id() + " (deck " + r.deck() + ") reachable from BOARDING");
        }

        // bays: the widest class fits on the pad and the space above is open through the hangar field (64 blocks)
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) {
            ShipClass c = b.maxWidth() >= 7 ? ShipClass.CONDOR : ShipClass.KESTREL;
            check(c.width <= b.maxWidth(), "bay class");
            BlockPos port = at(origin, b.port());
            Vec3 park = Docks.park(port, b.port().facing(), c);
            AABB box = Docks.footprint(park, Docks.parkYaw(b.port().facing()), c, 64);
            check(level.noCollision(box), "bay " + b.number() + ": a " + c.id() + " fits and the sky above is clear");
            check(level.getBlockState(BlockPos.containing(park.x, port.getY() - 1, park.z)).is(OdysseyDecor.DECK), "bay " + b.number() + " pad is deck");
            check(level.getBlockState(BlockPos.containing(park.x, origin.getY() + 14, park.z)).is(OdysseyDecor.HANGAR_FIELD),
                "bay " + b.number() + " is under the hangar field");
        }

        // the decks carry power: a battery on each power tap sees one grid per deck, and every powered machine the
        // builder placed is in one of them (so the taps feed them all)
        Set<BlockPos> powered = new HashSet<>();
        for (Anchor a : OdysseyLayout.POWER_TAPS) {
            BlockPos tap = at(origin, a);
            level.setBlock(tap, ModBlocks.BATTERY.defaultBlockState(), Block.UPDATE_ALL);
            powered.addAll(PowerGrids.of(level).gridAt(level, tap).nodes());
            level.setBlock(tap, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        int machines = 0, unpowered = 0;
        for (int x = 0; x < OdysseyLayout.W; x++) for (int y = 0; y < OdysseyLayout.H; y++) for (int z = 0; z < OdysseyLayout.L; z++) {
            BlockPos q = origin.offset(x, y, z);
            if (level.getBlockEntity(q) instanceof com.starhaven.power.PowerNode) {
                machines++;
                if (!powered.contains(q)) unpowered++;
            }
        }
        check(machines >= 40 && unpowered == 0, unpowered + " of " + machines + " powered machines are not on a tap's grid");
        com.starhaven.Starhaven.LOG.info("[odyssey test] {} rooms, {} berths, {} bays, {} standing cells reachable from BOARDING, "
            + "{} powered machines all on the {} power taps' grids", OdysseyLayout.ROOMS.size(), OdysseyLayout.BERTHS.size(),
            OdysseyLayout.BAYS.size(), seen.size(), machines, OdysseyLayout.POWER_TAPS.size());
        h.succeed();
    }

    private static void expect(ServerLevel level, BlockPos origin, List<Anchor> anchors, Block block) {
        for (Anchor a : anchors) check(level.getBlockState(at(origin, a)).is(block), "anchor " + a + " holds " + block);
    }

    private static boolean passable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Standing cells reachable from BOARDING: feet and head free, something solid below; steps of one block; lifts. */
    private static Set<Long> walk(ServerLevel level, BlockPos origin) {
        Set<Long> lifts = new HashSet<>();
        for (int[] l : OdysseyLayout.LIFTS) lifts.add(((long) l[0] << 32) | l[1]);
        BlockPos start = at(origin, OdysseyLayout.BOARDING);
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start.asLong());
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos c = queue.poll();
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos n = c.relative(d).above(dy);
                    if (n.getX() < origin.getX() || n.getX() >= origin.getX() + OdysseyLayout.W || n.getZ() < origin.getZ()
                        || n.getZ() >= origin.getZ() + OdysseyLayout.L || n.getY() <= origin.getY()) continue;
                    if (seen.contains(n.asLong()) || !standable(level, n)) continue;
                    if (dy == 1 && !passable(level, c.above(2))) continue;
                    seen.add(n.asLong());
                    queue.add(n);
                }
            }
            int lx = c.getX() - origin.getX(), lz = c.getZ() - origin.getZ();
            if (lifts.contains(((long) lx << 32) | lz)) {
                for (int y : new int[]{2, OdysseyLayout.DECK_FLOOR_Y[1] + 2}) {
                    BlockPos n = new BlockPos(c.getX(), origin.getY() + y, c.getZ());
                    if (!seen.contains(n.asLong()) && standable(level, n)) {
                        seen.add(n.asLong());
                        queue.add(n);
                    }
                }
            }
        }
        return seen;
    }

    private static boolean standable(ServerLevel level, BlockPos pos) {
        return passable(level, pos) && passable(level, pos.above()) && !passable(level, pos.below());
    }

    /**
     * Boarding from a spacewalk: the shell's box is the drawn hull, the airlock lets you out just beside it, and a
     * crosshair-style look-up from there (far from the shell's centre, in other entity sections) finds the shell.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void odysseyHullIsClickableFromTheAirlock(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Vec3 centre = h.absoluteVec(new Vec3(0.5, 2, 0.5)).add(0, 200, 0);
        for (float yaw : new float[] {0, 90, 180, 270, 37}) {
            com.starhaven.odyssey.OdysseyEntity shell = com.starhaven.odyssey.OdysseyEntities.ODYSSEY.create(level);
            check(shell != null, "an Odyssey shell can be made");
            shell.moveTo(centre.x, centre.y, centre.z, yaw, 0);
            shell.setBoundingBox(com.starhaven.odyssey.Odysseys.drawnHullBox(shell.position(), yaw));
            level.addFreshEntity(shell);
            try {
                AABB box = shell.getBoundingBox();
                check(box.getXsize() >= 74 && box.getZsize() >= 74, "the box covers the drawn hull at yaw " + yaw + ": " + box);
                VesselRecord v = new VesselRecord(-902, "Test Odyssey", ShipClass.WAYFARER, 902);
                v.ground = centre;
                v.yaw = yaw;
                Vec3 out = com.starhaven.odyssey.Odysseys.airlockPoint(v);
                Vec3 eye = out.add(0, 1.62, 0);
                // outside the drawn hull itself (its beam, in the ship's own frame; the box is larger at diagonal headings)
                Vec3 local = out.subtract(centre).yRot(yaw * net.minecraft.util.Mth.DEG_TO_RAD);
                check(Math.abs(local.x) - 0.3 > com.starhaven.odyssey.Odysseys.DRAWN_BEAM,
                    "the airlock lets you out beside the hull, not inside it, at yaw " + yaw + ": " + local);
                if (yaw % 90 == 0) check(!box.contains(eye), "at a square heading the exit is outside the box too: " + out + " vs " + box);
                check(out.distanceTo(centre) > 32, "the exit is far from the shell's centre (other entity sections)");
                // look back at the hull: the facing Vessels.exit gives, 3 blocks of reach, the box a crosshair pick uses
                Vec3 look = Vec3.directionFromRotation(0, yaw + 90);
                Vec3 end = eye.add(look.scale(3));
                // a crosshair starting inside the box hits it at once, otherwise it must reach the box within 3 blocks
                check(box.contains(eye) || box.clip(eye, end).isPresent(), "facing the port, the hull is within reach at yaw " + yaw);
                List<net.minecraft.world.entity.Entity> hits = level.getEntities((net.minecraft.world.entity.Entity) null,
                    new AABB(eye, end).inflate(1), e -> e.isPickable());
                check(hits.contains(shell), "a look-up from the airlock finds the hull at yaw " + yaw + " (found " + hits + ")");
            } finally {
                shell.discard();
            }
            check(!com.starhaven.odyssey.OdysseyEntity.LOADED.contains(shell), "a removed shell leaves the look-up list");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void odysseyTickedBuildRunsOnceAndKeepsChanges(GameTestHelper h) {
        ServerLevel level = interiors(h);
        VesselRecord v = new VesselRecord(-901, "Test Odyssey", ShipClass.WAYFARER, 901);
        BlockPos origin = v.cellOrigin();
        int[] fitouts = {0};
        BiConsumer<ServerLevel, BlockPos> saved = OdysseyInterior.FITOUT;
        OdysseyInterior.FITOUT = (l, o) -> {
            if (o.equals(origin)) fitouts[0]++;
        };
        OdysseyInterior.ensure(level, v);
        OdysseyInterior.ensure(level, v); // idempotent while queued
        check(OdysseyInterior.building(v), "the build is queued");
        long started = level.getGameTime();
        h.succeedWhen(() -> {
            if (!v.interiorBuilt) throw new GameTestAssertException("still building: " + OdysseyInterior.progress(v));
            OdysseyInterior.FITOUT = saved;
            check(level.getGameTime() - started >= OdysseyLayout.L / OdysseyInterior.SLICES_PER_TICK - 1, "spread over ticks");
            check(fitouts[0] == 1, "FITOUT once: " + fitouts[0]);
            // a player's change after the build survives another ensure
            BlockPos boarding = at(origin, OdysseyLayout.BOARDING);
            level.setBlock(boarding, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
            OdysseyInterior.ensure(level, v);
            check(!OdysseyInterior.building(v), "nothing queued once built");
            BlockState s = level.getBlockState(boarding);
            level.setBlock(boarding, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            check(s.is(Blocks.CHEST), "player changes are never rebuilt");
        });
    }
}

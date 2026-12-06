package com.starhaven.test;

import com.starhaven.furniture.Furniture;
import com.starhaven.furniture.SeatEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.CockpitSeats;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.SubmersibleEntity;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleSeats;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 7A vehicles: every seat you can sit in puts you at its generated seat facing forward (the body held to the
 * nose, only the head turns), getting out never puts you inside a block or the vehicle (and under water, into air
 * where there is air), and the hull probe keeps a vehicle's overhanging nose out of walls without stopping it on the
 * steps it climbs.
 */
public final class VehicleSeatGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** Pilots and drivers of every vehicle and spacecraft: generated seat, body toward the nose, a safe exit. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "stage7a_vehicles")
    public void everyDriverSitsAtTheGeneratedSeatFacingForward(GameTestHelper h) {
        Object[][] rows = {
            {ModEntities.ROVER, VehicleSeats.ROVER_UP, VehicleSeats.ROVER_FORWARD},
            {ModEntities.EXOSUIT, VehicleSeats.EXOSUIT_UP, VehicleSeats.EXOSUIT_FORWARD},
            {ModEntities.SUBMERSIBLE, VehicleSeats.SUBMARINE_UP, VehicleSeats.SUBMARINE_FORWARD},
            // Stage 7J: spacecraft seats are model-relative; the hull is drawn centred on the pad (ShipClass.drawnOffset)
            {ModEntities.SKYLARK, CockpitSeats.SKYLARK_UP, CockpitSeats.SKYLARK_FORWARD - com.starhaven.space.ShipClass.SKYLARK.drawnOffset()},
            {ModEntities.KESTREL, CockpitSeats.KESTREL_UP, CockpitSeats.KESTREL_FORWARD - com.starhaven.space.ShipClass.KESTREL.drawnOffset()},
            {ModEntities.CONDOR, CockpitSeats.CONDOR_UP, CockpitSeats.CONDOR_FORWARD - com.starhaven.space.ShipClass.CONDOR.drawnOffset()}};
        for (int x = -4; x <= 12; x++) for (int z = -4; z <= 12; z++) h.setBlock(x, 1, z, Blocks.STONE);
        for (Object[] row : rows) {
            @SuppressWarnings("unchecked") EntityType<? extends Entity> type = (EntityType<? extends Entity>) row[0];
            double up = (double) row[1], forward = (double) row[2];
            Entity v = type.create(h.getLevel());
            Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 4.5));
            v.moveTo(at.x, at.y, at.z, 90, 0);      // nose to the west: forward is -x
            h.getLevel().addFreshEntity(v);
            Player p = h.makeMockPlayer(GameType.SURVIVAL);
            p.moveTo(at.x + 6, at.y, at.z, 0, 0);
            check(p.startRiding(v, true), type + " boards");
            String n = EntityType.getKey(type).getPath();
            Vec3 rel = v.getPassengerRidingPosition(p).subtract(v.position());
            check(Math.abs(-rel.x - forward) < 1e-4 && Math.abs(rel.y - up) < 1e-4 && Math.abs(rel.z) < 1e-4,
                n + ": driver at the generated seat (" + up + " up, " + forward + " forward): " + rel);
            // the body is held toward the nose whatever the head does; the feet hang 0.6 below the seat
            p.setYBodyRot(10);
            p.setYHeadRot(170);
            v.positionRider(p);
            check(Math.abs(p.yBodyRot - v.getYRot()) < 1e-3, n + ": body faces the nose after positioning: " + p.yBodyRot);
            check(Math.abs(p.getY() - v.getY() - (up - 0.6)) < 1e-4, n + ": feet 0.6 below the seat: " + (p.getY() - v.getY()));
            p.setYBodyRot(-60);
            v.onPassengerTurned(p);
            check(Math.abs(p.yBodyRot - v.getYRot()) < 1e-3, n + ": body faces the nose after turning the head: " + p.yBodyRot);
            Vec3 exit = v.getDismountLocationForPassenger(p);
            AABB box = p.getDimensions(Pose.STANDING).makeBoundingBox(exit);
            check(!box.intersects(v.getBoundingBox()) && h.getLevel().noCollision(p, box), n + ": exit spot is free: " + exit);
            p.stopRiding();
            v.discard();
        }
        h.succeed();
    }

    /** Planetary vehicles: the seat carries the drawn body's tilt and bob (client drawing state; upright on servers). */
    @GameTest(template = EMPTY_STRUCTURE, batch = "stage7a_vehicles")
    public void seatFollowsTheDrawnBody(GameTestHelper h) {
        RoverEntity rover = ModEntities.ROVER.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        rover.moveTo(at.x, at.y, at.z, 0, 0);       // nose to the south: forward is +z
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        check(p.startRiding(rover, true), "boards");
        check(rover.riderPitch(1) == 0 && rover.riderRoll(1) == 0, "a rover nobody draws is upright");
        // nose up 20 degrees over a step: the seat (0.625 up, 0.875 forward) rotates about the contact point
        rover.bodyPitch = rover.bodyPitchO = -20;
        Vec3 rel = rover.getPassengerRidingPosition(p).subtract(rover.position());
        double a = Math.toRadians(20);
        double y = VehicleSeats.ROVER_UP * Math.cos(a) + VehicleSeats.ROVER_FORWARD * Math.sin(a);
        double z = VehicleSeats.ROVER_FORWARD * Math.cos(a) - VehicleSeats.ROVER_UP * Math.sin(a);
        check(Math.abs(rel.y - y) < 1e-4 && Math.abs(rel.z - z) < 1e-4 && Math.abs(rel.x) < 1e-4, "seat pitched with the nose: " + rel
            + " expected y " + y + " z " + z);
        rover.bodyPitch = rover.bodyPitchO = 0;
        rover.bob = rover.bobO = 0.05f;
        rel = rover.getPassengerRidingPosition(p).subtract(rover.position());
        check(Math.abs(rel.y - VehicleSeats.ROVER_UP - 0.05) < 1e-4, "seat rides the bob: " + rel);
        p.stopRiding();
        h.succeed();
    }

    /** Getting out next to a wall, in a trench, and under water: never inside a block, into air when there is air. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "stage7a_vehicles", timeoutTicks = 100)
    public void exitsAreNeverInsideAWall(GameTestHelper h) {
        for (int x = -4; x <= 12; x++) for (int z = -4; z <= 12; z++) h.setBlock(x, 1, z, Blocks.STONE);
        // a rover with a 3-high wall along its port side and one 2 blocks off its starboard side: a trench
        for (int z = -4; z <= 12; z++) for (int y = 2; y <= 4; y++) {
            h.setBlock(6, y, z, Blocks.STONE);
            h.setBlock(1, y, z, Blocks.STONE);
        }
        RoverEntity rover = ModEntities.ROVER.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(3.5, 2, 4.5));
        rover.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(rover);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        check(p.startRiding(rover, true), "boards the rover");
        Vec3 exit = rover.getDismountLocationForPassenger(p);
        check(rover.freeStandingSpot(p, exit), "rover in a trench: free exit " + exit.subtract(rover.position()));
        p.stopRiding();
        rover.discard();

        // a water pool (8 x 8, 6 deep) with air above: a sub near the bottom lets you out with your head in the air
        for (int x = -2; x <= 10; x++) for (int z = -2; z <= 10; z++) for (int y = 2; y <= 12; y++) {
            boolean wall = x == -2 || x == 10 || z == -2 || z == 10;
            h.setBlock(x, y, z, wall ? Blocks.STONE : y <= 7 ? Blocks.WATER : Blocks.AIR);
        }
        SubmersibleEntity sub = ModEntities.SUBMERSIBLE.create(h.getLevel());
        Vec3 sa = h.absoluteVec(new Vec3(4.5, 4.2, 4.5));
        sub.moveTo(sa.x, sa.y, sa.z, 0, 0);
        h.getLevel().addFreshEntity(sub);
        h.runAfterDelay(2, () -> {
            Player diver = h.makeMockPlayer(GameType.SURVIVAL);
            check(sub.isInWater(), "sub is in the water");
            check(diver.startRiding(sub, true), "boards the sub");
            Vec3 out = sub.getDismountLocationForPassenger(diver);
            check(sub.freeStandingSpot(diver, out), "sub: free exit " + out.subtract(sub.position()));
            BlockPos eye = BlockPos.containing(out.x, out.y + diver.getDimensions(Pose.STANDING).eyeHeight(), out.z);
            check(!h.getLevel().getFluidState(eye).is(FluidTags.WATER), "sub near the surface: the head comes out in air " + out.subtract(sub.position()));
            diver.stopRiding();
            // now an ice lid right over the water: no air within reach, so a free spot in the water (never in the ice)
            for (int x = -1; x <= 9; x++) for (int z = -1; z <= 9; z++) {
                for (int y = 8; y <= 12; y++) h.setBlock(x, y, z, Blocks.PACKED_ICE);
            }
            check(diver.startRiding(sub, true), "boards again");
            Vec3 under = sub.getDismountLocationForPassenger(diver);
            check(sub.freeStandingSpot(diver, under), "sub under ice: free exit in the water " + under.subtract(sub.position()));
            diver.stopRiding();
            sub.discard();
            h.succeed();
        });
    }

    /** The overhang probe: a nose into a 2-high wall is refused; a climbable step and a staircase are not. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "stage7a_vehicles")
    public void hullProbeKeepsNosesOutOfWalls(GameTestHelper h) {
        for (int x = -4; x <= 12; x++) for (int z = -4; z <= 12; z++) h.setBlock(x, 1, z, Blocks.STONE);
        RoverEntity rover = ModEntities.ROVER.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 4.0));
        rover.moveTo(at.x, at.y, at.z, 0, 0);       // facing +z; hitbox to z 5.3, nose to 6.31
        h.getLevel().addFreshEntity(rover);
        check(!rover.hullHits(at, 0), "open ground: nothing in the way");
        for (int x = 1; x <= 8; x++) h.setBlock(x, 2, 6, Blocks.STONE);
        check(h.getLevel().noCollision(rover, rover.getBoundingBox()), "the square hitbox alone never touches the step");
        check(!rover.hullHits(at, 0), "a 1-block step under the nose is climbable: no stop");
        for (int x = 1; x <= 8; x++) h.setBlock(x, 3, 6, Blocks.STONE);
        check(rover.hullHits(at, 0), "a 2-high wall under the nose stops the rover (vanilla let the nose a block into it)");
        check(!rover.hullHits(at, 180), "reversing away from it is free");
        // a staircase: step 1 just past the hitbox, step 2 under the nose -> the rover climbs, the probe lets it
        for (int x = 1; x <= 8; x++) {
            h.setBlock(x, 3, 6, Blocks.AIR);
            h.setBlock(x, 2, 5, Blocks.STONE);
            h.setBlock(x, 2, 6, Blocks.STONE);
            h.setBlock(x, 3, 6, Blocks.STONE);
        }
        Vec3 stairs = h.absoluteVec(new Vec3(4.5, 2, 3.7));    // hitbox front on step 1 (z 5), nose 6.01 over step 2 (z 6)
        check(!rover.hullHits(stairs, 0), "a staircase of 1-block steps stays climbable");
        rover.discard();
        // the Selkie: its bubble is 1.36 blocks ahead of the hitbox, the pilot's eye just behind the hitbox face
        for (int x = -2; x <= 10; x++) for (int z = -2; z <= 10; z++) for (int y = 2; y <= 6; y++) h.setBlock(x, y, z, Blocks.WATER);
        for (int x = 1; x <= 8; x++) for (int y = 2; y <= 6; y++) h.setBlock(x, y, 8, Blocks.STONE);
        SubmersibleEntity sub = ModEntities.SUBMERSIBLE.create(h.getLevel());
        Vec3 sa = h.absoluteVec(new Vec3(4.5, 3, 5.7));     // hitbox to z 6.9, bubble to 8.26
        sub.moveTo(sa.x, sa.y, sa.z, 0, 0);
        h.getLevel().addFreshEntity(sub);
        check(h.getLevel().noCollision(sub, sub.getBoundingBox()), "the sub's hitbox alone is clear of the wall");
        check(sub.hullHits(sa, 0), "the sub's bubble would be in the wall: refused");
        check(!sub.hullHits(sa, 180), "turned away it is free");
        sub.discard();
        h.succeed();
    }

    /** Chairs (the Wayfarer's bridge and cabin chairs, the Odyssey's captain's chair): on the cushion, facing forward. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "stage7a_vehicles", timeoutTicks = 60)
    public void chairsSeatYouOnTheCushionFacingForward(GameTestHelper h) {
        for (int x = -2; x <= 8; x++) for (int z = -2; z <= 8; z++) h.setBlock(x, 1, z, Blocks.STONE);
        Object[][] chairs = {{ModBlocks.CHAIR, 0.5, Direction.EAST}, {com.starhaven.odyssey.OdysseyDecor.CAPTAIN_CHAIR, 0.5625, Direction.SOUTH},
            {com.starhaven.odyssey.OdysseyDecor.SOFA, 0.5, Direction.WEST}};
        int x = 1;
        for (Object[] c : chairs) {
            Block block = (Block) c[0];
            double cushion = (double) c[1];
            Direction facing = (Direction) c[2];
            BlockPos rel = new BlockPos(x, 2, 3);
            x += 2;
            h.setBlock(rel, block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
            BlockPos pos = h.absolutePos(rel);
            var player = h.makeMockServerPlayerInLevel();
            player.moveTo(pos.getX() + 0.5, pos.getY() + 3, pos.getZ() - 2.5, 0, 0);
            Furniture.sit(player, pos, cushion);
            String n = block.getDescriptionId();
            check(player.getVehicle() instanceof SeatEntity, n + ": seated");
            SeatEntity seat = (SeatEntity) player.getVehicle();
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(seat.getYRot() - facing.toYRot())) < 1e-3, n + ": seat faces " + facing);
            double hips = seat.getPassengerRidingPosition(player).y - pos.getY();
            check(Math.abs(hips - cushion) < 1e-4, n + ": hips on the cushion top " + cushion + ": " + hips);
            player.setYBodyRot(facing.toYRot() + 150);
            seat.onPassengerTurned(player);
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(player.yBodyRot - facing.toYRot())) < 1e-3, n + ": body faces forward");
            Vec3 out = seat.getDismountLocationForPassenger(player);
            AABB box = player.getDimensions(Pose.STANDING).makeBoundingBox(out);
            check(h.getLevel().noCollision(player, box), n + ": stands up into free space " + out);
            Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
            check(out.subtract(Vec3.atBottomCenterOf(pos)).dot(front) > 0.5, n + ": stands up in front of the chair");
            player.stopRiding();
            player.discard();
        }
        h.succeed();
    }
}

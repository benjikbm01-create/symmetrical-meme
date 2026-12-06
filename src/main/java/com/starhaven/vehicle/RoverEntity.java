package com.starhaven.vehicle;

import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Pathfinder Rover: fast, roomy surface transport. W/S throttle and reverse, A/D steer, jump = brake, sneak = get out,
 * inventory key = rover screen. Climbs one-block steps (1.5 with Torque Motors); slows down in dust storms. A full
 * battery lasts about 17 minutes of driving (25 with a Battery Cell).
 */
public class RoverEntity extends VehicleEntity {

    public static final int CAPACITY = 24_000;
    public static final double TOP_SPEED = 0.42, REVERSE_SPEED = 0.15;

    /** Signed speed along the heading (blocks per tick), client side for the driver. */
    private double speed;
    /** Wheel roll angle for the renderer (radians). */
    public float wheelRoll, wheelRollO;
    /** Suspension for the renderer (client): body pitch and roll following the ground under the wheels, and a bob. */
    public float bodyPitch, bodyPitchO, bodyRoll, bodyRollO, bob, bobO;

    public RoverEntity(EntityType<? extends RoverEntity> type, Level level) {
        super(type, level);
    }

    @Override public int baseCapacity() { return CAPACITY; }
    @Override public int baseCargo() { return 18; }
    @Override public int kind() { return 0; }
    @Override public double cameraDistance() { return 6.5; }
    @Override protected double seatUp() { return VehicleSeats.ROVER_UP; }
    @Override protected double seatForward() { return VehicleSeats.ROVER_FORWARD; }
    @Override protected double[] hull() { return new double[]{VehicleSeats.ROVER_NOSE, VehicleSeats.ROVER_TAIL, VehicleSeats.ROVER_HALF_WIDTH, VehicleSeats.ROVER_HEIGHT}; }
    @Override protected void hullBlocked() { speed = 0; }

    // the suspension as drawn (client): the body pitches and rolls over its wheels and bobs; the driver rides along
    @Override public float riderPitch(float partial) { return -Mth.lerp(partial, bodyPitchO, bodyPitch); }
    @Override public float riderRoll(float partial) { return Mth.lerp(partial, bodyRollO, bodyRoll); }
    @Override public float riderLift(float partial) { return Mth.lerp(partial, bobO, bob); }

    @Override
    public float maxUpStep() {
        return has(VehicleUpgrade.TORQUE_MOTORS) ? 1.5f : 1.05f;
    }

    @Override
    protected void drive(VehicleControls.Input input) {
        boolean power = energy() > 0;
        double top = TOP_SPEED * (has(VehicleUpgrade.TORQUE_MOTORS) ? 1.3 : 1.0);
        if (level().isClientSide()) top *= 1 - 0.3 * ClientWeatherView.intensity();     // dust storm: drive slower
        double target = !power ? 0 : input.forward() > 0 ? top * input.forward() : input.forward() < 0 ? -REVERSE_SPEED : 0;
        if (input.jump()) {
            speed *= 0.75;                                      // brake
        } else if (Math.abs(target) > Math.abs(speed) || Math.signum(target) != Math.signum(speed) && target != 0) {
            speed += Mth.clamp(target - speed, -0.018, 0.018);  // accelerate
        } else {
            speed *= onGround() ? 0.965 : 0.995;                // roll out
        }
        if (Math.abs(speed) < 0.002 && input.forward() == 0) speed = 0;
        // steering: tighter when slow, reversed when backing up, none when stopped
        double grip = Mth.clamp(Math.abs(speed) / 0.12, 0, 1);
        float turn = (float) (input.strafe() * 3.6 * grip * Math.signum(speed == 0 ? 1 : speed));
        setYRot(getYRot() - turn);
        Vec3 heading = Vec3.directionFromRotation(0, getYRot());
        Vec3 v = getDeltaMovement();
        double vy = onGround() ? -0.04 : v.y - gravity();
        setDeltaMovement(heading.x * speed, Math.max(vy, -2.5), heading.z * speed);
        if (horizontalCollision) speed *= 0.4;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            wheelRollO = wheelRoll;
            double moved = new Vec3(getX() - xo, 0, getZ() - zo).length();
            double dir = Vec3.directionFromRotation(0, getYRot()).dot(new Vec3(getX() - xo, 0, getZ() - zo));
            wheelRoll += (float) (Math.signum(dir) * moved / 0.55);     // wheel radius ~0.55 blocks
            suspension(moved);
            if (!isControlledByLocalInstance()) {
                // Stage 7J: everyone but the driver reads the steering from how the rover turns (drive() turns it
                // strafe * 3.6° * grip a tick), so the front wheels steer on every client with no extra traffic
                double grip = Mth.clamp(moved / 0.12, 0, 1);
                float est = grip < 0.05 ? clientSteer * 0.9f
                    : (float) Mth.clamp(-deltaYaw / (3.6 * grip * (dir < 0 ? -1 : 1)), -1, 1);
                clientSteer = Mth.lerp(0.5f, clientSteer, est);
            }
        } else if (driver() != null && tickCount % 40 == 0 && Math.abs(getX() - xo) + Math.abs(getZ() - zo) > 0.02) {
            // motor hum for everyone else while it moves (the driver hears a continuous loop on the client)
            level().playSound(driver() instanceof Player p ? p : null, blockPosition(), ModSounds.ROVER_MOTOR, SoundSource.NEUTRAL, 0.45f, 1.0f);   // Stage 7 mix: was 0.6
        }
        if (!level().isClientSide() && driver() instanceof ServerPlayer sp && has(VehicleUpgrade.SCANNER_MAST) && tickCount % 40 == 0) {
            com.starhaven.explore.Detector.mastPing(sp, this);
        }
        if (!level().isClientSide() && driver() instanceof ServerPlayer sp && headlights() && has(VehicleUpgrade.ROVER_FLOODLIGHTS)
            && tickCount % 20 == 0 && level().getMaxLocalRawBrightness(blockPosition().above()) < 8) {
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 15 * 20, 0, true, false, false));
        }
    }

    /** Ground height under a wheel (local offsets in blocks: x right, z forward), for the suspension. */
    private double groundUnder(double right, double forward) {
        Vec3 f = Vec3.directionFromRotation(0, getYRot()), r = new Vec3(-f.z, 0, f.x);
        Vec3 p = position().add(f.scale(forward)).add(r.scale(right));
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dy = 1; dy >= -2; dy--) {
            pos.set(Mth.floor(p.x), Mth.floor(getY()) + dy, Mth.floor(p.z));
            var shape = level().getBlockState(pos).getCollisionShape(level(), pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return getY() - 0.6;
    }

    private void suspension(double moved) {
        bodyPitchO = bodyPitch;
        bodyRollO = bodyRoll;
        bobO = bob;
        double fl = groundUnder(-0.95, 1.15), fr = groundUnder(0.95, 1.15), rl = groundUnder(-0.95, -1.15), rr = groundUnder(0.95, -1.15);
        float pitch = (float) Math.toDegrees(Math.atan2((rl + rr) / 2 - (fl + fr) / 2, 2.3));
        float roll = (float) Math.toDegrees(Math.atan2((fl + rl) / 2 - (fr + rr) / 2, 1.9));
        bodyPitch = Mth.lerp(0.25f, bodyPitch, Mth.clamp(pitch, -25, 25));
        bodyRoll = Mth.lerp(0.25f, bodyRoll, Mth.clamp(roll, -20, 20));
        // a little bounce on rough ground, more at speed
        bob = (float) (Mth.sin(tickCount * 1.7f) * Math.min(1, moved / TOP_SPEED) * 0.025);
    }

    @Override
    protected void boarded(ServerPlayer player) {
        level().playSound(null, blockPosition(), ModSounds.ROVER_START, SoundSource.NEUTRAL, 0.8f, 1.0f);
        com.starhaven.advancement.Milestones.award(player, "rover");
    }

    @Override
    protected double energyUse(double moved, boolean occupied) {
        double use = 0;
        if (moved > 0.01) use += 1.2 * Math.min(1.5, moved / TOP_SPEED) * (has(VehicleUpgrade.TORQUE_MOTORS) ? 1.2 : 1.0);
        if (occupied) use += 0.15;                                   // cab air and heating
        if (headlights() && occupied) use += has(VehicleUpgrade.ROVER_FLOODLIGHTS) ? 0.15 : 0.05;
        return use;
    }
}

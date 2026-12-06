package com.starhaven.vehicle;

import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Selkie Submersible: a one-person exploration sub for Europa's ocean (and any deep water). It flies through water in
 * three dimensions — forward goes where you look, up and down included; jump rises straight up — and it turns towards
 * your view. A sealed, pressurised cabin: its own battery (40,000 E), its own air (40 minutes), 9 cargo slots and
 * headlights that let you see in the dark. The plain hull is rated to 30 blocks below Europa's ocean surface (y 16);
 * the Pressure Hull upgrade removes the limit. Out of water it cannot move. Upgrades at a Garage Console: battery, air,
 * pressure hull, cargo, floodlights, sonar and efficient thrusters. Charges and refills its air on a Vehicle Charging
 * Pad on an oxygen network (underwater habitats moor it there); packs into a crate like the rover.
 */
public class SubmersibleEntity extends VehicleEntity {

    public static final int CAPACITY = 40_000;
    public static final double SPEED = 0.2;
    /** Without the Pressure Hull, the sub cannot dive below this height on Europa (30 blocks under the ocean surface). */
    public static final int RATED_FLOOR = com.starhaven.destination.WorldShapes.EUROPA_SEA - 30;

    /** Propeller angle for the renderer (client). */
    public float propeller, propellerO;
    private int sonarCooldown;
    /** Steering feel (degrees): no turn inside the deadzone; full turn rate this far off the nose. */
    public static final float STEER_DEADZONE = 12f, STEER_FULL = 75f, PITCH_DEADZONE = 8f;
    /** Rise speed (blocks/tick) of a sub with an empty battery. */
    public static final double FLOAT_UP = 0.05;

    public SubmersibleEntity(EntityType<? extends SubmersibleEntity> type, Level level) {
        super(type, level);
    }

    @Override public int baseCapacity() { return CAPACITY; }
    @Override public int baseCargo() { return 9; }
    @Override public int kind() { return 2; }
    @Override public double cameraDistance() { return 6.0; }
    @Override protected double seatUp() { return VehicleSeats.SUBMARINE_UP; }
    @Override protected double seatForward() { return VehicleSeats.SUBMARINE_FORWARD; }
    @Override protected double[] hull() { return new double[]{VehicleSeats.SUBMARINE_NOSE, VehicleSeats.SUBMARINE_TAIL, VehicleSeats.SUBMARINE_HALF_WIDTH, VehicleSeats.SUBMARINE_HEIGHT}; }

    public boolean submerged() {
        return isInWater() || level().getFluidState(BlockPos.containing(getX(), getY() + 0.6, getZ())).is(FluidTags.WATER);
    }

    public boolean depthLimited() {
        return !has(VehicleUpgrade.SUB_PRESSURE_HULL) && level().dimension().equals(Planets.EUROPA_KEY);
    }

    @Override
    protected void drive(VehicleControls.Input input) {
        Entity pilot = getControllingPassenger();
        boolean power = energy() > 0;
        Vec3 v = getDeltaMovement();
        if (!submerged()) {
            // stranded: falls like a boat out of water, no thrust
            setDeltaMovement(v.x * 0.8, Math.max(v.y - gravity(), -2.0), v.z * 0.8);
            return;
        }
        // steering: a ±12° deadzone, then a turn rate growing to 4.5°/tick at 75° off the nose
        if (pilot != null) setYRot(steerToward(getYRot(), pilot.getYRot(), STEER_DEADZONE, STEER_FULL, 4.5f));
        double speed = SPEED * (has(VehicleUpgrade.SUB_EFFICIENT_THRUSTERS) ? 1.15 : 1.0);
        Vec3 thrust = Vec3.ZERO;
        if (power && pilot != null) {
            float pitch = pitchWithDeadzone(pilot.getXRot(), PITCH_DEADZONE, 70f) * Mth.DEG_TO_RAD;
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            Vec3 look = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
            Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
            thrust = look.scale(input.forward()).add(side.scale(input.strafe() * 0.6));
            if (input.jump()) thrust = thrust.add(0, 0.8, 0);
            if (thrust.lengthSqr() > 1) thrust = thrust.normalize();
            thrust = thrust.scale(speed);
        }
        double drag = 0.86;
        double vy = v.y * drag + thrust.y * (1 - drag);
        // buoyancy (Stage 5): with power the trim tanks hold depth exactly, piloted or parked; with a dead battery the
        // sub floats slowly up to the surface (or the ice), so it is never lost on the sea floor
        if (!power) vy = Math.min(vy + 0.004, FLOAT_UP);
        // rated depth: the hull refuses to go deeper and warns
        if (depthLimited() && getY() < RATED_FLOOR + 1 && vy < 0) {
            vy = Math.max(vy, 0.02);
            if (!level().isClientSide() && tickCount % 40 == 0 && driver() instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.starhaven.sub_depth_limit").withStyle(ChatFormatting.GOLD), true);
                level().playSound(null, blockPosition(), ModSounds.EUROPA_ICE_CREAK, SoundSource.NEUTRAL, 0.6f, 1.4f);
            }
        }
        setDeltaMovement(v.x * drag + thrust.x * (1 - drag), vy, v.z * drag + thrust.z * (1 - drag));
    }

    @Override
    protected double energyUse(double moved, boolean occupied) {
        if (!occupied) return 0;
        double use = 0.08 + moved * 6.0;           // ~15 minutes of steady cruising on a full battery
        if (headlights()) use += has(VehicleUpgrade.SUB_FLOODLIGHTS) ? 0.15 : 0.05;
        if (has(VehicleUpgrade.SUB_SONAR)) use += 0.03;
        if (has(VehicleUpgrade.SUB_EFFICIENT_THRUSTERS)) use *= 0.67;
        return use;
    }

    @Override
    public boolean isNoGravity() {
        return submerged();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            propellerO = propeller;
            double moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo).length();
            propeller += (float) Math.min(1.2, moved * 6 + (getControllingPassenger() != null && energy() > 0 ? 0.15 : 0));
            return;
        }
        if (!(driver() instanceof ServerPlayer sp)) return;
        // a sealed cabin: the pilot never drowns while the sub has air
        if (lifeSupport()) sp.setAirSupply(sp.getMaxAirSupply());
        if (headlights() && energy() > 0) {
            sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15 * 20, 0, true, false, false));
            if (has(VehicleUpgrade.SUB_FLOODLIGHTS)) sp.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 15 * 20, 0, true, false, false));
        }
        if (submerged() && energy() > 0 && tickCount % 60 == 0 && getDeltaMovement().lengthSqr() > 0.002) {
            level().playSound(sp, blockPosition(), ModSounds.SUBMARINE_MOTOR, SoundSource.NEUTRAL, 0.5f, 1.0f);
        }
        if (has(VehicleUpgrade.SUB_SONAR) && energy() > 0 && --sonarCooldown <= 0) {
            sonarCooldown = 80;
            sonar((ServerLevel) level(), sp);
        }
        if (tickCount % 20 == 0 && !submerged() && getDeltaMovement().horizontalDistanceSqr() < 1e-4) {
            com.starhaven.guide.Hints.show(sp, "submersible_out_of_water");
        }
    }

    /** Sonar: the nearest vent, abandoned site terminal or sulfide ore within 48 blocks, on the action bar. */
    private void sonar(ServerLevel level, ServerPlayer sp) {
        BlockPos here = blockPosition(), best = null;
        String what = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-48, -24, -48), here.offset(48, 24, 48))) {
            if ((p.getX() + p.getY() + p.getZ()) % 2 != 0) continue;   // a coarse sweep is plenty for a ping
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            String kind = s.is(ModBlocks.HYDROTHERMAL_VENT) ? "vent" : s.is(ModBlocks.DATA_TERMINAL) ? "terminal"
                : s.is(ModBlocks.VENT_SULFIDE_ORE) ? "ore" : null;
            if (kind == null) continue;
            double d = p.distSqr(here);
            if (d < bestD) {
                bestD = d;
                best = p.immutable();
                what = kind;
            }
        }
        level.playSound(null, here, ModSounds.SUBMARINE_SONAR, SoundSource.NEUTRAL, 0.7f, 1.0f);
        if (best == null) {
            sp.displayClientMessage(Component.translatable("message.starhaven.sonar_nothing").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        int dist = (int) Math.sqrt(bestD);
        int dy = best.getY() - here.getY();
        sp.displayClientMessage(Component.translatable("message.starhaven.sonar_" + what, dist, (dy >= 0 ? "↑" : "↓") + Math.abs(dy))
            .withStyle(ChatFormatting.AQUA), true);
    }
}

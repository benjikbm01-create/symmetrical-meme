package com.starhaven.mixin.client;

import com.starhaven.client.vehicle.RiderTilt;
import com.starhaven.ship.CockpitVehicle;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third-person views from a vehicle seat: vanilla puts the camera 4 blocks behind the head, which for a spacecraft is
 * inside its own hull. Seated in a {@link CockpitVehicle}, the camera backs off to that vehicle's distance instead
 * (still pulled in by terrain like vanilla, since the distance goes through the same block check).
 *
 * <p>Stage 7: in first person the eye rides the drawn cab. When the vehicle's body tilts (rover suspension, exosuit
 * stride, a spacecraft's climb-out) the seated body tilts about its seat ({@link RiderTilt}), and the camera moves to
 * where that tilted head's eye is, so it keeps its generated clearance from the windshield and roof.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Entity entity;

    @Shadow
    private boolean detached;

    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float starhaven$vehicleDistance(float distance) {
        if (entity != null && entity.getVehicle() instanceof CockpitVehicle vehicle) {
            return Math.max(distance, (float) vehicle.cameraDistance());
        }
        return distance;
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void starhaven$eyeRidesTheCab(BlockGetter level, Entity focused, boolean thirdPerson, boolean mirror, float partial,
                                          CallbackInfo ci) {
        if (focused != null) starhaven$shake(focused, partial);
        if (detached || focused == null || !(focused.getVehicle() instanceof CockpitVehicle)) return;
        Vec3 offset = RiderTilt.eyeOffset(focused, partial);
        if (offset != Vec3.ZERO) setPosition(getPosition().add(offset));
    }

    /**
     * Stage 7K: the launch and landing rumble. Aboard (or near) a shuttle in its hold-down, climb-out, descent burn or
     * touchdown the view trembles a little. Off with {@code client.reduced_motion = 1}; vanilla's Screen Effects slider
     * scales it (0 % = none).
     */
    private void starhaven$shake(Entity focused, float partial) {
        // off with the config option or with the accessibility setting "Reduced motion and flashes"
        if (com.starhaven.config.StarhavenConfig.REDUCED_MOTION.get() != 0 || com.starhaven.client.settings.ClientSettings.reducedMotion()) return;
        float scale = net.minecraft.client.Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (scale <= 0) return;
        float strength = 0;
        if (focused.getVehicle() instanceof com.starhaven.ship.SkylarkEntity ship) {
            strength = ship.shake(partial);
        } else {
            for (var ship : focused.level().getEntitiesOfClass(com.starhaven.ship.SkylarkEntity.class, focused.getBoundingBox().inflate(32))) {
                float near = 1 - (float) Math.min(1, ship.distanceTo(focused) / 32.0);
                strength = Math.max(strength, ship.shake(partial) * near * 0.6f);
            }
        }
        if (strength <= 0.001f) return;
        float time = focused.tickCount + partial;
        double a = 0.05 * strength * scale;
        double dx = a * (net.minecraft.util.Mth.sin(time * 2.3f) * 0.6 + net.minecraft.util.Mth.sin(time * 5.7f + 1.3f) * 0.4);
        double dy = a * (net.minecraft.util.Mth.sin(time * 3.1f + 0.7f) * 0.6 + net.minecraft.util.Mth.sin(time * 6.9f) * 0.4);
        double dz = a * net.minecraft.util.Mth.sin(time * 2.7f + 2.1f);
        setPosition(getPosition().add(dx, dy, dz));
    }
}

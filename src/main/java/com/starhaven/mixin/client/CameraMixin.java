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
        if (detached || focused == null || !(focused.getVehicle() instanceof CockpitVehicle)) return;
        Vec3 offset = RiderTilt.eyeOffset(focused, partial);
        if (offset != Vec3.ZERO) setPosition(getPosition().add(offset));
    }
}

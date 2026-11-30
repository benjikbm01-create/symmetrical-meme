package com.starhaven.mixin.client;

import com.starhaven.ship.CockpitVehicle;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Third-person views from a vehicle seat: vanilla puts the camera 4 blocks behind the head, which for a spacecraft is
 * inside its own hull. Seated in a {@link CockpitVehicle}, the camera backs off to that vehicle's distance instead
 * (still pulled in by terrain like vanilla, since the distance goes through the same block check).
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Entity entity;

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float starhaven$vehicleDistance(float distance) {
        if (entity != null && entity.getVehicle() instanceof CockpitVehicle vehicle) {
            return Math.max(distance, (float) vehicle.cameraDistance());
        }
        return distance;
    }
}

package com.starhaven.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starhaven.client.vehicle.RiderTilt;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stage 7: a player seated in a {@link com.starhaven.ship.CockpitVehicle} whose body is drawn tilted (rover suspension,
 * exosuit stride, a spacecraft's climb-out) is drawn tilted with it, about the seat, so the seated body stays where the
 * model generator checked it (see {@link RiderTilt}). Upright vehicles and everyone else are untouched.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void starhaven$tiltWithTheSeat(LivingEntity entity, PoseStack pose, float bob, float bodyYaw, float partial,
                                           float scale, CallbackInfo ci) {
        RiderTilt.applyToBody(entity, pose, partial, scale);
    }
}

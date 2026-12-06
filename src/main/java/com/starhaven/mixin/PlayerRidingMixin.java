package com.starhaven.mixin;

import com.starhaven.ship.SkylarkEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nobody steps out of a spacecraft that is not landed (Stage 7K): not during the countdown (abort it first), ground
 * maneuvering (set down first), the launch, a journey or trip, or a set-down. On the ground Shift leaves the ship as
 * usual. Runs on both sides (the decision is common).
 */
@Mixin(Player.class)
public abstract class PlayerRidingMixin {

    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void starhaven$stayAboardInFlight(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.getVehicle() instanceof SkylarkEntity ship) {
            if (ship.state() != SkylarkEntity.State.LANDED) cir.setReturnValue(false);
        }
    }
}

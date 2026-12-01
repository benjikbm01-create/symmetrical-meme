package com.starhaven.mixin;

import com.starhaven.ship.SkylarkEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stage 5 local flight: Shift is "descend" while a spacecraft is airborne, so it must not make the rider step out
 * (into the sky). On the ground Shift still leaves the ship as usual. Runs on both sides (the decision is common).
 */
@Mixin(Player.class)
public abstract class PlayerRidingMixin {

    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void starhaven$stayAboardInFlight(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.getVehicle() instanceof SkylarkEntity ship) {
            SkylarkEntity.State s = ship.state();
            if (s == SkylarkEntity.State.FLYING || s == SkylarkEntity.State.DESCENDING) cir.setReturnValue(false);
        }
    }
}

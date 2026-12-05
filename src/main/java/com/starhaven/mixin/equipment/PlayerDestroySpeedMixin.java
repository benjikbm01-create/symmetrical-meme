package com.starhaven.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.starhaven.equipment.EquipmentAbilities;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Stage 7D water mining: no under-water or floating slowdown with a water-mining tool or the full sea set. */
@Mixin(Player.class)
public abstract class PlayerDestroySpeedMixin {

    @ModifyExpressionValue(method = "getDestroySpeed", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean starhaven$noWaterSlowdown(boolean underWater) {
        return underWater && !EquipmentAbilities.ignoresWater((Player) (Object) this);
    }

    @ModifyExpressionValue(method = "getDestroySpeed", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    private boolean starhaven$swimmingCountsAsStanding(boolean onGround) {
        return onGround || EquipmentAbilities.standsInWater((Player) (Object) this);
    }
}

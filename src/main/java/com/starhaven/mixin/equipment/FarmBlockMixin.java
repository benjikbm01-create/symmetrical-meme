package com.starhaven.mixin.equipment;

import com.starhaven.equipment.EquipmentAbilities;
import com.starhaven.equipment.FamilyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stage 7D garden boots: landing on farmland never tramples it (the fall itself still counts as a normal fall). */
@Mixin(FarmBlock.class)
public abstract class FarmBlockMixin {

    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void starhaven$gardenStep(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance, CallbackInfo ci) {
        if (entity instanceof LivingEntity living && EquipmentAbilities.wearsAbility(living, FamilyItem.Ability.GARDEN_STEP)) {
            entity.causeFallDamage(fallDistance, 1.0f, entity.damageSources().fall());
            ci.cancel();
        }
    }
}

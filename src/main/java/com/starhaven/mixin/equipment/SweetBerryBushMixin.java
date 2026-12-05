package com.starhaven.mixin.equipment;

import com.starhaven.equipment.EquipmentAbilities;
import com.starhaven.equipment.FamilyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stage 7D garden boots: berry bushes neither scratch nor hold back a gardener. */
@Mixin(SweetBerryBushBlock.class)
public abstract class SweetBerryBushMixin {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void starhaven$gardenStep(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (entity instanceof LivingEntity living && EquipmentAbilities.wearsAbility(living, FamilyItem.Ability.GARDEN_STEP)) ci.cancel();
    }
}

package com.starhaven.mixin;

import com.starhaven.ancient.ruin.Wards;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stage 7E: no liquid can be poured into an active ward. */
@Mixin(BucketItem.class)
public abstract class BucketWardMixin {

    @Inject(method = "emptyContents", at = @At("HEAD"), cancellable = true)
    private void starhaven$keepWards(Player player, Level level, BlockPos pos, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer sp && !Wards.mayChange(sp, pos)) cir.setReturnValue(false);
    }
}

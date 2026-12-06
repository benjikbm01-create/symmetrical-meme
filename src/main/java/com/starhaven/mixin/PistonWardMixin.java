package com.starhaven.mixin;

import com.starhaven.ancient.ruin.Wards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stage 7E: pistons cannot push or pull blocks of an active ward. */
@Mixin(PistonBaseBlock.class)
public abstract class PistonWardMixin {

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void starhaven$keepWards(BlockState state, Level level, BlockPos pos, Direction dir, boolean destroy, Direction facing,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof ServerLevel && !state.isAir() && Wards.isWarded(level, pos)) cir.setReturnValue(false);
    }
}

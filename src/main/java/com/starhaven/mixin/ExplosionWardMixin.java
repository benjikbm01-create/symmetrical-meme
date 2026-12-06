package com.starhaven.mixin;

import com.starhaven.ancient.ruin.Wards;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stage 7E: an explosion never breaks the blocks of an active ward (a warded puzzle room or arena of a ruin). */
@Mixin(Explosion.class)
public abstract class ExplosionWardMixin {

    @Shadow
    @Final
    private Level level;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void starhaven$keepWards(boolean spawnParticles, CallbackInfo ci) {
        Wards.filterExplosion(level, ((Explosion) (Object) this).getToBlow());
    }
}

package com.starboundfrontier.mixin;

import com.starboundfrontier.spacecraft.SpacecraftHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notifies spacecraft once loading (including Fabric data attachments) is complete. */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "load", at = @At("TAIL"))
    private void sbf$afterLoad(CompoundTag tag, CallbackInfo ci) {
        if (this instanceof SpacecraftHolder holder) holder.sbf$afterLoad();
    }
}

package com.starboundfrontier.mixin;

import com.starboundfrontier.block.AttachmentBacked;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets attachment-backed block entities resynchronise once loading (including Fabric attachments) has finished. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {

    @Inject(method = "loadWithComponents", at = @At("TAIL"))
    private void sbf$afterLoad(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (this instanceof AttachmentBacked backed) backed.sbf$afterLoad();
    }
}

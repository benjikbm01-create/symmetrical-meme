package com.starhaven.mixin.iris;

import com.starhaven.client.compat.IrisSpacePipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stage 7A sky fixes: when Iris builds the pipeline for a Starhaven dimension while a foreign shader pack is active, it
 * builds it from the same pack with Starhaven's space/air overrides ({@link IrisSpacePipelines}). Applied only with Iris
 * installed ({@link IrisMixinPlugin}); targets Iris by name, so Starhaven never needs Iris to compile or run. If a
 * future Iris renames the method the injection is skipped (require 0) and the pack simply runs unchanged.
 */
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public abstract class IrisPipelineMixin {

    @Inject(method = "createPipeline", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void starhaven$dimensionPipeline(CallbackInfoReturnable<Object> cir) {
        Object pipeline = IrisSpacePipelines.pipeline();
        if (pipeline != null) cir.setReturnValue(pipeline);
    }
}

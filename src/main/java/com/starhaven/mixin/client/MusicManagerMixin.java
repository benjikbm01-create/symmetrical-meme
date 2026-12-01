package com.starhaven.mixin.client;

import com.starhaven.client.audio.MusicDirector;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While Starhaven's music director plays (its places, optionally Earth), Minecraft's own music manager stays quiet. */
@Mixin(MusicManager.class)
public abstract class MusicManagerMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void starhaven$director(CallbackInfo ci) {
        if (MusicDirector.active()) {
            ((MusicManager) (Object) this).stopPlaying();
            ci.cancel();
        }
    }
}

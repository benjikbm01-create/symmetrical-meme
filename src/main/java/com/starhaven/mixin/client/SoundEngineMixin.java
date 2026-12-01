package com.starhaven.mixin.client;

import com.starhaven.client.audio.AudioMixer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Starhaven's client mixer: every sound's volume is multiplied by its Starhaven group volume and muffled by the vacuum
 * filter ({@link AudioMixer#factor}); warning repeats are rate-limited and a few server one-shots that a client loop
 * already covers are dropped ({@link AudioMixer#veto}); a newly started sound gets the vacuum low-pass at once.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void starhaven$mix(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        float f = AudioMixer.factor(sound);
        if (f != 1f) cir.setReturnValue(Mth.clamp(cir.getReturnValueF() * f, 0f, 1f));
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void starhaven$veto(SoundInstance sound, CallbackInfo ci) {
        if (AudioMixer.veto(sound)) ci.cancel();
    }

    @Inject(method = "play", at = @At("TAIL"))
    private void starhaven$started(SoundInstance sound, CallbackInfo ci) {
        AudioMixer.started((SoundEngine) (Object) this, sound);
    }
}

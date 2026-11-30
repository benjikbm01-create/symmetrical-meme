package com.starhaven.mixin.client;

import com.starhaven.client.ClientState;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mars music by situation: a tense track while a dust storm blows (it takes over at once), a calm, warm one inside a
 * Martian habitat (it waits for the current track to end, so music never restarts as you walk in and out).
 * Everywhere else the region's own music plays. Volume follows the game's Music slider (silence = 0 %).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMusicMixin {

    private static final Music STORM = new Music(ModSounds.MUSIC_MARS_STORM, 20, 400, true);
    private static final Music HABITAT = new Music(ModSounds.MUSIC_MARS_HABITAT, 200, 900, false);

    @Inject(method = "getSituationalMusic", at = @At("HEAD"), cancellable = true)
    private void starhaven$marsMusic(CallbackInfoReturnable<Music> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || mc.level == null || !mc.level.dimension().equals(Planets.MARS_KEY)) return;
        if (ClientWeatherView.phase() == 2 || ClientWeatherView.intensity() > 0.5f) cir.setReturnValue(STORM);
        else if (ClientState.air == Breathing.Air.HABITAT) cir.setReturnValue(HABITAT);
    }
}

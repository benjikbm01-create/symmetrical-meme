package com.starhaven.mixin.client;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

/** Read access to the playing channels, so the vacuum filter can reach sounds that are already playing. */
@Mixin(SoundEngine.class)
public interface SoundEngineAccessor {

    @Accessor("instanceToChannel")
    Map<SoundInstance, ChannelAccess.ChannelHandle> starhaven$channels();

    @Accessor("loaded")
    boolean starhaven$loaded();

    @Invoker("calculateVolume")
    float starhaven$volume(SoundInstance sound);
}

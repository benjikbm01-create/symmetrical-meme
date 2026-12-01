package com.starhaven.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The OpenAL source of a channel, for the vacuum low-pass (EFX direct filter). */
@Mixin(Channel.class)
public interface ChannelAccessor {

    @Accessor("source")
    int starhaven$source();
}

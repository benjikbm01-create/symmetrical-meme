package com.starhaven.creature;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves a species' {@link Species.Sound} at runtime: the Starhaven event ({@code starhaven:creature.<species>.<event>})
 * when the audio work has registered it, otherwise the vanilla fallback, otherwise nothing. Results are cached (the
 * sound registry is frozen once the game has started).
 */
public final class CreatureSounds {

    private static final Map<String, java.util.Optional<SoundEvent>> CACHE = new ConcurrentHashMap<>();

    private CreatureSounds() {}

    public static SoundEvent resolve(Species.Sound sound) {
        if (sound == null || sound == Species.Sound.NONE) return null;
        return CACHE.computeIfAbsent(sound.id() + "|" + sound.fallback(), k -> {
            SoundEvent s = lookup(sound.id());
            return java.util.Optional.ofNullable(s != null ? s : lookup(sound.fallback()));
        }).orElse(null);
    }

    private static SoundEvent lookup(String id) {
        if (id == null || id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? null : BuiltInRegistries.SOUND_EVENT.getOptional(rl).orElse(null);
    }

    /** Plays a species sound at an entity for everyone nearby (server side). */
    public static void play(Entity at, Species.Sound sound) {
        SoundEvent e = resolve(sound);
        if (e == null || at.level().isClientSide) return;
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), e, at.getSoundSource(), sound.volume(),
            sound.pitch() * (0.9f + at.getRandom().nextFloat() * 0.2f));
    }
}

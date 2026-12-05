package com.starhaven.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Sound events that stay registered for ever (registry ids are permanent) but must never be heard again.
 * <p>
 * Stage 7: the helmet breathing (Stage 5's {@code breath.*} takes) was removed completely at players' request. Its five
 * events still exist, pointing at one tiny silent file, and {@link AudioMixer#veto} drops any attempt to play them; on
 * every world change, death and disconnect {@link #stopAll()} also stops any that an older client or another source
 * might have started. Oxygen consumption, the oxygen warnings, the suit's other cues, vehicles, ambience and music are
 * unchanged.
 */
public final class RetiredSounds {

    private static final String[] BREATH = {"breath.inhale", "breath.exhale", "breath.inhale_heavy", "breath.exhale_heavy", "breath.gasp"};

    private RetiredSounds() {}

    /** Whether this Starhaven sound must never play. */
    public static boolean retired(ResourceLocation id) {
        return "starhaven".equals(id.getNamespace()) && id.getPath().startsWith("breath.");
    }

    /** Stops every retired sound that might be playing (cheap: five lookups). */
    public static void stopAll() {
        var sounds = Minecraft.getInstance().getSoundManager();
        for (String b : BREATH) sounds.stop(ResourceLocation.fromNamespaceAndPath("starhaven", b), null);
    }
}

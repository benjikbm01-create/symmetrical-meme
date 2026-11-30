package com.starhaven.world;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A destination. Stage 1 has two: Earth and the Moon.
 *
 * @param gravity    fraction of Earth gravity (drives the gravity attribute and fall damage)
 * @param sunlight   solar panel output multiplier in percent of Earth's
 * @param breathable whether the open air can be breathed (otherwise: vacuum)
 */
public record Planet(String id, ResourceKey<Level> dimension, boolean breathable, double gravity, int sunlight, int colour) {

    public Component displayName() {
        return Component.translatable("planet.starhaven." + id);
    }

    public Component description() {
        return Component.translatable("planet.starhaven." + id + ".desc");
    }
}

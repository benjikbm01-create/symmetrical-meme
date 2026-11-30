package com.starhaven.world;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A place a spacecraft can travel to: a planet's surface or the orbit around it.
 *
 * @param body       the celestial body ("earth" or "moon"); an orbit and its surface share the body
 * @param orbit      true for an orbital environment (zero gravity, always sunlit, needs a station to arrive at)
 * @param gravity    fraction of Earth gravity (drives the gravity attribute and fall damage)
 * @param sunlight   solar panel output multiplier in percent of Earth's
 * @param breathable whether the open air can be breathed (otherwise: vacuum)
 */
public record Planet(String id, String body, boolean orbit, ResourceKey<Level> dimension, boolean breathable, double gravity,
                     int sunlight, int colour) {

    public Component displayName() {
        return Component.translatable("planet.starhaven." + id);
    }

    public Component description() {
        return Component.translatable("planet.starhaven." + id + ".desc");
    }
}

package com.starhaven.world;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Set;

/**
 * A place a spacecraft can travel to: a planet's or moon's surface, or the orbit around a body.
 *
 * @param body       the celestial body ("earth", "moon", "europa", ...); an orbit and its surface share the body
 * @param orbit      true for an orbital environment (zero gravity, always sunlit, needs a station to arrive at)
 * @param gravity    fraction of Earth gravity (drives the gravity attribute and fall damage)
 * @param sunlight   solar panel output multiplier in percent of Earth's
 * @param breathable whether the open air can be breathed (otherwise: vacuum or a toxic atmosphere)
 * @param system     the planetary system ("earth" holds Earth and the Moon, "jupiter" holds Jupiter and Europa...):
 *                   journeys inside one system are short hops, journeys between systems are interplanetary
 * @param au         mean distance of the system from the Sun in astronomical units (distances, travel times, fuel)
 * @param hazards    what the open environment does to an astronaut beyond vacuum (see {@link Hazard})
 */
public record Planet(String id, String body, boolean orbit, ResourceKey<Level> dimension, boolean breathable, double gravity,
                     int sunlight, int colour, String system, double au, Set<Hazard> hazards) {

    /** Environmental dangers of a place, each answered by suit modules, vehicles or habitats. */
    public enum Hazard {
        /** Scorching surface (Mercury by day, Venus): suit coolers double oxygen use without Thermal Lining. */
        HEAT,
        /** Deep cold (Titan, Europa, Enceladus): suit heaters double oxygen use without Thermal Lining. */
        COLD,
        /** Crushing atmosphere (Venus): hurts without the Pressure Layer suit module. */
        PRESSURE,
        /** Sulfuric acid haze (Venus): wears the suit down without the Pressure Layer's ceramic skin. */
        CORROSION,
        /** Strong radiation belts (Jupiter, Europa): dose builds four times faster without shielding. */
        RADIATION,
        /** No sunlight at the surface worth having (deep haze): solar panels are poor. */
        DARK
    }

    /** The Stage 1–3 places (no extra hazards; Mars handles its own cold and storms). */
    public Planet(String id, String body, boolean orbit, ResourceKey<Level> dimension, boolean breathable, double gravity,
                  int sunlight, int colour, String system, double au) {
        this(id, body, orbit, dimension, breathable, gravity, sunlight, colour, system, au, EnumSet.noneOf(Hazard.class));
    }

    public boolean has(Hazard hazard) {
        return hazards.contains(hazard);
    }

    public Component displayName() {
        return Component.translatable("planet.starhaven." + id);
    }

    public Component description() {
        return Component.translatable("planet.starhaven." + id + ".desc");
    }
}

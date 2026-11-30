package com.starboundfrontier.space;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * Starbound Frontier's navigation-level description of a celestial body.
 * <p>
 * Ad Astra owns the authoritative environment data (gravity, oxygen, temperature, tier, orbit dimension) in its
 * {@code data/ad_astra/planets/*.json}. This record only adds what Ad Astra does not model: where the body sits in
 * its system, how expensive it is to climb out of its gravity well, and how much atmosphere it has for drag and
 * aerobraking. Loaded from {@code data/<namespace>/starbound/celestial_bodies/*.json}.
 *
 * @param dimension       the body's surface dimension (the Ad Astra planet key, e.g. {@code ad_astra:moon},
 *                        {@code minecraft:overworld} for Earth)
 * @param system          solar system id (matches Ad Astra's {@code solar_system})
 * @param parent          for moons: the planet they orbit. Transfers to/from a moon go through its parent.
 * @param orbitRadius     planets only: distance from the star in astronomical units (gameplay approximation)
 * @param parentTransfer  moons only: delta-v (km/s) between the parent's orbit and the moon's orbit
 * @param ascent          delta-v (km/s) from the surface to low orbit, already including typical gravity/drag loss
 * @param atmosphere      atmosphere density relative to Earth (0 = vacuum). Drives engine efficiency during
 *                        ascent and the aerobraking discount on descent.
 * @param mapColor        RGB colour used on the navigation computer's system map
 * @param roles           translation keys describing the body's permanent industrial roles
 * @param heatShielding   heat protection level a spacecraft needs to land on the surface (e.g. Venus)
 * @param radiationShielding radiation protection level needed to land on the surface (e.g. Mercury)
 */
public record CelestialBody(
    ResourceLocation dimension,
    ResourceLocation system,
    Optional<ResourceLocation> parent,
    double orbitRadius,
    double parentTransfer,
    double ascent,
    double atmosphere,
    int mapColor,
    List<String> roles,
    int heatShielding,
    int radiationShielding
) {
    public static final Codec<CelestialBody> CODEC = RecordCodecBuilder.create(i -> i.group(
        ResourceLocation.CODEC.fieldOf("dimension").forGetter(CelestialBody::dimension),
        ResourceLocation.CODEC.fieldOf("system").forGetter(CelestialBody::system),
        ResourceLocation.CODEC.optionalFieldOf("parent").forGetter(CelestialBody::parent),
        Codec.DOUBLE.optionalFieldOf("orbit_radius", 1.0).forGetter(CelestialBody::orbitRadius),
        Codec.DOUBLE.optionalFieldOf("parent_transfer", 0.0).forGetter(CelestialBody::parentTransfer),
        Codec.DOUBLE.fieldOf("ascent").forGetter(CelestialBody::ascent),
        Codec.DOUBLE.optionalFieldOf("atmosphere", 0.0).forGetter(CelestialBody::atmosphere),
        Codec.INT.optionalFieldOf("map_color", 0xAAAAAA).forGetter(CelestialBody::mapColor),
        Codec.STRING.listOf().optionalFieldOf("roles", List.of()).forGetter(CelestialBody::roles),
        Codec.INT.optionalFieldOf("heat_shielding", 0).forGetter(CelestialBody::heatShielding),
        Codec.INT.optionalFieldOf("radiation_shielding", 0).forGetter(CelestialBody::radiationShielding)
    ).apply(i, CelestialBody::new));

    /** Fraction of the descent delta-v that the atmosphere removes through aerobraking (capped at 85%). */
    public double aerobrakeFraction() {
        return Math.min(0.85, 0.7 * atmosphere);
    }

    /** Delta-v needed to land from low orbit. Airless bodies need a full powered descent. */
    public double descent() {
        return descent(1.0);
    }

    /** Landing delta-v with a heat shield that lets the atmosphere absorb more (capped at 92%). */
    public double descent(double aerobrakeMultiplier) {
        double fraction = aerobrakeMultiplier == 1.0 ? aerobrakeFraction() : Math.min(0.92, aerobrakeFraction() * aerobrakeMultiplier);
        return ascent * (1.0 - fraction);
    }

    public boolean isMoon() {
        return parent.isPresent();
    }

    public String translationKey() {
        return "body." + dimension.getNamespace() + "." + dimension.getPath();
    }
}

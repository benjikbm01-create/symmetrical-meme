package com.starhaven.obsidian;

import com.starhaven.world.Planet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.List;

/**
 * Stage 6F: the places of the Obsidian system, an ember-orange star about 87 light years from the Sun: a staging orbit
 * and three dangerous, industrially valuable worlds. Listed in {@link com.starhaven.world.Planets#ALL}.
 *
 * <p>This class must not read any static field of {@code Planets} (it is loaded while {@code Planets} initialises):
 * it builds its own keys and uses the system id as a literal.
 */
public final class ObsidianPlanets {

    /** The star and system id (= {@code Planets.OBSIDIAN_STAR.id()}). */
    public static final String SYSTEM = "obsidian";

    public static final ResourceKey<Level> OBSIDIAN_ORBIT_KEY = key("obsidian_orbit");
    public static final ResourceKey<Level> FERRUS_KEY = key("ferrus");
    public static final ResourceKey<Level> TEMPEST_KEY = key("tempest");
    public static final ResourceKey<Level> INFERNUM_KEY = key("infernum");

    // "au" is each world's distance from the Obsidian star (interstellar crossings are a special case in Planets).
    /** Obsidian orbit: high above Ferrus and its debris ring, the system's staging point. The orbit shares Ferrus' body,
     *  so a ship that cannot dock comes down on Ferrus. */
    public static final Planet OBSIDIAN_ORBIT = new Planet("obsidian_orbit", "ferrus", true, OBSIDIAN_ORBIT_KEY, false, 0.0, 150,
        0xFF8A4A, SYSTEM, 1.0);
    /** Ferrus: a heavy metallic world (1.35 g) of iron-red dunes, metal mountains and deep ore caverns; cold thin air. */
    public static final Planet FERRUS = new Planet("ferrus", "ferrus", false, FERRUS_KEY, false, 1.35, 80, 0xA4542E, SYSTEM, 1.0,
        EnumSet.of(Planet.Hazard.COLD));
    /** Tempest: plains, conductive spires and sheltered valleys under a permanent storm deck; predictable lightning storms. */
    public static final Planet TEMPEST = new Planet("tempest", "tempest", false, TEMPEST_KEY, false, 0.85, 35, 0x4A6A9A, SYSTEM, 1.6,
        EnumSet.of(Planet.Hazard.DARK));
    /** Infernum: immense volcanoes, glowing fissures and magma caverns close to the star; radiant heat near the fissures. */
    public static final Planet INFERNUM = new Planet("infernum", "infernum", false, INFERNUM_KEY, false, 1.1, 150, 0xD8401C, SYSTEM, 0.5,
        EnumSet.of(Planet.Hazard.HEAT));

    /** In travel order: the orbit first (the staging point), then the worlds as the guide recommends them. */
    public static final List<Planet> ALL = List.of(OBSIDIAN_ORBIT, FERRUS, TEMPEST, INFERNUM);

    private ObsidianPlanets() {}

    private static ResourceKey<Level> key(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("starhaven", id));
    }

    /** Whether a dimension is one of the Obsidian system's. */
    public static boolean isObsidian(ResourceKey<Level> dim) {
        return dim.equals(OBSIDIAN_ORBIT_KEY) || dim.equals(FERRUS_KEY) || dim.equals(TEMPEST_KEY) || dim.equals(INFERNUM_KEY);
    }

    /** Leaving the surface (fuel, Skylark baseline): Ferrus' gravity makes it the most expensive climb of any world but Venus. */
    public static int climb(String id) {
        return switch (id) {
            case "ferrus" -> 560;
            case "tempest" -> 340;
            case "infernum" -> 400;
            default -> -1;
        };
    }

    /** Coming down: Tempest's storm deck and Infernum's thermals need a careful (costlier) descent. */
    public static int descent(String id) {
        return switch (id) {
            case "ferrus" -> 210;
            case "tempest" -> 160;
            case "infernum" -> 190;
            default -> -1;
        };
    }

    /** Distance of a world from the Obsidian star, km (in-system distances add two of these). */
    public static long starDistanceKm(String body) {
        return switch (body) {
            case "infernum" -> 72_000_000L;
            case "ferrus" -> 148_000_000L;
            case "tempest" -> 236_000_000L;
            default -> -1;
        };
    }
}

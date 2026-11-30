package com.starhaven.world;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** The destinations of Stage 1, their environments and the fuel cost of every route. */
public final class Planets {

    public static final ResourceKey<Level> MOON_KEY = ResourceKey.create(Registries.DIMENSION, Starhaven.id("moon"));

    public static final Planet EARTH = new Planet("earth", Level.OVERWORLD, true, 1.0, 100, 0x3D7FD1);
    public static final Planet MOON = new Planet("moon", MOON_KEY, false, 0.165, 150, 0xB8BDC4);

    public static final List<Planet> ALL = List.of(EARTH, MOON);

    private Planets() {}

    public static Optional<Planet> of(ResourceKey<Level> dimension) {
        return ALL.stream().filter(p -> p.dimension().equals(dimension)).findFirst();
    }

    public static Optional<Planet> byId(String id) {
        return ALL.stream().filter(p -> p.id().equals(id)).findFirst();
    }

    /** Dimensions we do not know (Nether, End, other mods) behave like Earth for breathing and gravity. */
    public static boolean breathable(Level level) {
        return of(level.dimension()).map(Planet::breathable).orElse(true);
    }

    public static double gravity(Level level) {
        return of(level.dimension()).map(Planet::gravity).orElse(1.0);
    }

    public static int sunlight(Level level) {
        return of(level.dimension()).map(Planet::sunlight).orElse(100);
    }

    /**
     * Fuel for a journey: leaving Earth's deep gravity well is expensive, leaving the Moon is cheap. Returns -1 when the
     * route does not exist (same body).
     */
    public static int fuelCost(Planet from, Planet to) {
        if (from.equals(to)) return -1;
        if (from == EARTH && to == MOON) return 600;
        if (from == MOON && to == EARTH) return 300;
        return -1;
    }

    /** Ticks spent in the transit sequence (between ascent and descent). */
    public static int transitTicks(Planet from, Planet to) {
        return 140;
    }
}

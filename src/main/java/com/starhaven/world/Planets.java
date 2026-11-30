package com.starhaven.world;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** The places of the Earth–Moon system, their environments, and the fuel and time every journey costs. */
public final class Planets {

    public static final ResourceKey<Level> MOON_KEY = key("moon");
    public static final ResourceKey<Level> EARTH_ORBIT_KEY = key("earth_orbit");
    public static final ResourceKey<Level> LUNAR_ORBIT_KEY = key("lunar_orbit");
    /** Where the walkable interiors of large vessels live (one cell per vessel). Not a destination. */
    public static final ResourceKey<Level> INTERIORS_KEY = key("vessel_interiors");

    public static final Planet EARTH = new Planet("earth", "earth", false, Level.OVERWORLD, true, 1.0, 100, 0x3D7FD1);
    public static final Planet EARTH_ORBIT = new Planet("earth_orbit", "earth", true, EARTH_ORBIT_KEY, false, 0.0, 140, 0x7FC4F0);
    public static final Planet MOON = new Planet("moon", "moon", false, MOON_KEY, false, 0.165, 150, 0xB8BDC4);
    public static final Planet LUNAR_ORBIT = new Planet("lunar_orbit", "moon", true, LUNAR_ORBIT_KEY, false, 0.0, 150, 0xD9DCE0);

    public static final List<Planet> ALL = List.of(EARTH, EARTH_ORBIT, MOON, LUNAR_ORBIT);

    private Planets() {}

    private static ResourceKey<Level> key(String id) {
        return ResourceKey.create(Registries.DIMENSION, Starhaven.id(id));
    }

    public static Optional<Planet> of(ResourceKey<Level> dimension) {
        return ALL.stream().filter(p -> p.dimension().equals(dimension)).findFirst();
    }

    public static Optional<Planet> byId(String id) {
        return ALL.stream().filter(p -> p.id().equals(id)).findFirst();
    }

    public static boolean isOrbit(Level level) {
        return of(level.dimension()).map(Planet::orbit).orElse(false);
    }

    public static boolean isInterior(Level level) {
        return level.dimension().equals(INTERIORS_KEY);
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

    /** Orbits are always in sunlight (no atmosphere, no night side worth simulating). */
    public static boolean sunlit(Level level) {
        return isOrbit(level) || level.isDay();
    }

    private static int index(Planet p) {
        return ALL.indexOf(p);
    }

    /**
     * Base fuel for a journey in a Skylark-class shuttle (other spacecraft scale it). Leaving Earth's surface is
     * expensive, dropping from orbit is cheap, and orbit-to-orbit hops sit in between. Rows: from, columns: to, in the
     * order of {@link #ALL}: Earth, Earth orbit, Moon, lunar orbit. -1 = same place.
     */
    private static final int[][] FUEL = {
        {-1, 400, 600, 550},
        {120, -1, 350, 250},
        {300, 300, -1, 120},
        {200, 250, 80, -1},
    };

    /** Straight-line distance shown in the navigation computer, in kilometres. */
    private static final long[][] DISTANCE_KM = {
        {0, 400, 384_400, 384_500},
        {400, 0, 384_000, 384_100},
        {384_400, 384_000, 0, 100},
        {384_500, 384_100, 100, 0},
    };

    public static int fuelCost(Planet from, Planet to) {
        return FUEL[index(from)][index(to)];
    }

    public static long distanceKm(Planet from, Planet to) {
        return DISTANCE_KM[index(from)][index(to)];
    }

    /** Ticks spent in the transit sequence (between departure and arrival): short hops within one body's system. */
    public static int transitTicks(Planet from, Planet to) {
        return from.body().equals(to.body()) ? 80 : 160;
    }
}

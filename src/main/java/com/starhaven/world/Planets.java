package com.starhaven.world;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** The places of the inner solar system (Earth, the Moon, Mars and their orbits), their environments, and the fuel and
 * time every journey costs. */
public final class Planets {

    public static final ResourceKey<Level> MOON_KEY = key("moon");
    public static final ResourceKey<Level> EARTH_ORBIT_KEY = key("earth_orbit");
    public static final ResourceKey<Level> LUNAR_ORBIT_KEY = key("lunar_orbit");
    public static final ResourceKey<Level> MARS_KEY = key("mars");
    public static final ResourceKey<Level> MARS_ORBIT_KEY = key("mars_orbit");
    /** Where the walkable interiors of large vessels live (one cell per vessel). Not a destination. */
    public static final ResourceKey<Level> INTERIORS_KEY = key("vessel_interiors");

    public static final Planet EARTH = new Planet("earth", "earth", false, Level.OVERWORLD, true, 1.0, 100, 0x3D7FD1);
    public static final Planet EARTH_ORBIT = new Planet("earth_orbit", "earth", true, EARTH_ORBIT_KEY, false, 0.0, 140, 0x7FC4F0);
    public static final Planet MOON = new Planet("moon", "moon", false, MOON_KEY, false, 0.165, 150, 0xB8BDC4);
    public static final Planet LUNAR_ORBIT = new Planet("lunar_orbit", "moon", true, LUNAR_ORBIT_KEY, false, 0.0, 150, 0xD9DCE0);

    /** Mars: 0.38 g, a thin unbreathable CO2 atmosphere, weaker sunlight (43 % of Earth's) and dust storms. */
    public static final Planet MARS = new Planet("mars", "mars", false, MARS_KEY, false, 0.38, 65, 0xC1663B);
    public static final Planet MARS_ORBIT = new Planet("mars_orbit", "mars", true, MARS_ORBIT_KEY, false, 0.0, 90, 0xE09A6E);

    public static final List<Planet> ALL = List.of(EARTH, EARTH_ORBIT, MOON, LUNAR_ORBIT, MARS, MARS_ORBIT);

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

    /** The surface below an orbit (or the place itself for a surface). */
    public static Planet surfaceOf(Planet p) {
        return ALL.stream().filter(q -> !q.orbit() && q.body().equals(p.body())).findFirst().orElse(EARTH);
    }

    /** The orbit around a body. */
    public static Planet orbitOf(Planet p) {
        return ALL.stream().filter(q -> q.orbit() && q.body().equals(p.body())).findFirst().orElse(EARTH_ORBIT);
    }

    public static boolean isMars(Level level) {
        return of(level.dimension()).map(p -> p.body().equals("mars")).orElse(false);
    }

    /**
     * Base fuel for a journey in a Skylark-class shuttle (other spacecraft scale it). Leaving Earth's surface is
     * expensive, dropping from orbit is cheap, and orbit-to-orbit hops sit in between. Mars is far: the journey costs
     * more than a Skylark can carry, a Kestrel needs nearly full tanks from an orbit (or a Fuel Pod from a surface), and
     * the way home needs fuel bought, carried or made on Mars. Rows: from, columns: to, in the order of {@link #ALL}:
     * Earth, Earth orbit, Moon, lunar orbit, Mars, Mars orbit. -1 = same place.
     */
    private static final int[][] FUEL = {
        {-1, 400, 600, 550, 3600, 3300},
        {120, -1, 350, 250, 3000, 2700},
        {300, 300, -1, 120, 3000, 2700},
        {200, 250, 80, -1, 2800, 2500},
        {3200, 2900, 3000, 2900, -1, 450},
        {2500, 2300, 2400, 2200, 250, -1},
    };

    /** Straight-line distance shown in the navigation computer, in kilometres (Mars at a close approach). */
    private static final long[][] DISTANCE_KM = {
        {0, 400, 384_400, 384_500, 78_340_000, 78_340_300},
        {400, 0, 384_000, 384_100, 78_339_600, 78_339_900},
        {384_400, 384_000, 0, 100, 78_200_000, 78_200_300},
        {384_500, 384_100, 100, 0, 78_199_900, 78_200_200},
        {78_340_000, 78_339_600, 78_200_000, 78_199_900, 0, 300},
        {78_340_300, 78_339_900, 78_200_300, 78_200_200, 300, 0},
    };

    public static int fuelCost(Planet from, Planet to) {
        return FUEL[index(from)][index(to)];
    }

    public static long distanceKm(Planet from, Planet to) {
        return DISTANCE_KM[index(from)][index(to)];
    }

    /** Ticks spent in the transit sequence (between departure and arrival): short hops within one body's system. */
    public static int transitTicks(Planet from, Planet to) {
        if (from.body().equals(to.body())) return 80;
        return from.body().equals("mars") || to.body().equals("mars") ? 400 : 160;
    }
}

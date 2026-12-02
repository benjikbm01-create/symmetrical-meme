package com.starhaven.world;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/** The places of the solar system (Earth and the Moon, Mars, Mercury, Venus, the asteroid belt, Jupiter and Europa,
 * Saturn, Titan and Enceladus), their environments, and the fuel and time every journey costs. */
public final class Planets {

    public static final ResourceKey<Level> MOON_KEY = key("moon");
    public static final ResourceKey<Level> EARTH_ORBIT_KEY = key("earth_orbit");
    public static final ResourceKey<Level> LUNAR_ORBIT_KEY = key("lunar_orbit");
    public static final ResourceKey<Level> MARS_KEY = key("mars");
    public static final ResourceKey<Level> MARS_ORBIT_KEY = key("mars_orbit");
    /** Where the walkable interiors of large vessels live (one cell per vessel). Not a destination. */
    public static final ResourceKey<Level> INTERIORS_KEY = key("vessel_interiors");

    // Stage 4
    public static final ResourceKey<Level> MERCURY_KEY = key("mercury");
    public static final ResourceKey<Level> VENUS_KEY = key("venus");
    public static final ResourceKey<Level> ASTEROID_BELT_KEY = key("asteroid_belt");
    public static final ResourceKey<Level> JUPITER_ORBIT_KEY = key("jupiter_orbit");
    public static final ResourceKey<Level> EUROPA_KEY = key("europa");
    public static final ResourceKey<Level> SATURN_ORBIT_KEY = key("saturn_orbit");
    public static final ResourceKey<Level> TITAN_KEY = key("titan");
    public static final ResourceKey<Level> ENCELADUS_KEY = key("enceladus");

    // Stage 5D: the Halcyon system (an orange-white star ~40 light years away)
    public static final ResourceKey<Level> HALCYON_ORBIT_KEY = key("halcyon_orbit");
    public static final ResourceKey<Level> VIRIDIA_KEY = key("viridia");
    public static final ResourceKey<Level> NERIDIA_KEY = key("neridia");
    public static final ResourceKey<Level> AETHERIS_KEY = key("aetheris");
    public static final ResourceKey<Level> VULKAR_KEY = key("vulkar");

    // Stage 6E: the Elysian system (a blue-white star, three living worlds)
    public static final ResourceKey<Level> ELYSIAN_ORBIT_KEY = key("elysian_orbit");
    public static final ResourceKey<Level> ZEPHYRIA_KEY = key("zephyria");
    public static final ResourceKey<Level> AURORA_KEY = key("aurora");
    public static final ResourceKey<Level> PELAGIA_KEY = key("pelagia");
    // Stage 6G: the Nyx system (a dim violet star; see com.starhaven.nyx)
    public static final ResourceKey<Level> NYX_ORBIT_KEY = key("nyx_orbit");
    public static final ResourceKey<Level> NOCTIS_KEY = key("noctis");
    public static final ResourceKey<Level> GLACIUS_KEY = key("glacius");
    public static final ResourceKey<Level> UMBRA_KEY = key("umbra");

    public static final Planet EARTH = new Planet("earth", "earth", false, Level.OVERWORLD, true, 1.0, 100, 0x3D7FD1, "earth", 1.0);
    public static final Planet EARTH_ORBIT = new Planet("earth_orbit", "earth", true, EARTH_ORBIT_KEY, false, 0.0, 140, 0x7FC4F0, "earth", 1.0);
    public static final Planet MOON = new Planet("moon", "moon", false, MOON_KEY, false, 0.165, 150, 0xB8BDC4, "earth", 1.0);
    public static final Planet LUNAR_ORBIT = new Planet("lunar_orbit", "moon", true, LUNAR_ORBIT_KEY, false, 0.0, 150, 0xD9DCE0, "earth", 1.0);

    /** Mars: 0.38 g, a thin unbreathable CO2 atmosphere, weaker sunlight (43 % of Earth's) and dust storms. */
    public static final Planet MARS = new Planet("mars", "mars", false, MARS_KEY, false, 0.38, 65, 0xC1663B, "mars", 1.52);
    public static final Planet MARS_ORBIT = new Planet("mars_orbit", "mars", true, MARS_ORBIT_KEY, false, 0.0, 90, 0xE09A6E, "mars", 1.52);

    /** Mercury: airless, cratered, a Sun three times wider than Earth's; scorching by day, frozen in shadowed valleys. */
    public static final Planet MERCURY = new Planet("mercury", "mercury", false, MERCURY_KEY, false, 0.38, 450, 0x9C8F86, "mercury", 0.39,
        EnumSet.of(Planet.Hazard.HEAT, Planet.Hazard.RADIATION));
    /** Venus: crushing, scorching, acidic air under a permanent amber overcast. Only reachable in a pressure hull. */
    public static final Planet VENUS = new Planet("venus", "venus", false, VENUS_KEY, false, 0.9, 30, 0xE3B96A, "venus", 0.72,
        EnumSet.of(Planet.Hazard.HEAT, Planet.Hazard.PRESSURE, Planet.Hazard.CORROSION, Planet.Hazard.DARK));
    /** The asteroid belt: drifting rock, ice and metal in near-zero gravity; ships moor beside a large asteroid. */
    public static final Planet ASTEROID_BELT = new Planet("asteroid_belt", "asteroid_belt", false, ASTEROID_BELT_KEY, false, 0.04, 14, 0x8D8378,
        "belt", 2.7, EnumSet.noneOf(Planet.Hazard.class));
    /** Jupiter orbit: no surface; stations, observation and radiation research above the cloud bands. */
    public static final Planet JUPITER_ORBIT = new Planet("jupiter_orbit", "jupiter", true, JUPITER_ORBIT_KEY, false, 0.0, 4, 0xD8A877, "jupiter", 5.2,
        EnumSet.of(Planet.Hazard.RADIATION));
    /** Europa: an ice shell over a dark ocean, Jupiter filling the sky. */
    public static final Planet EUROPA = new Planet("europa", "europa", false, EUROPA_KEY, false, 0.13, 4, 0xD9CFC0, "jupiter", 5.2,
        EnumSet.of(Planet.Hazard.COLD, Planet.Hazard.RADIATION));
    /** Saturn orbit: the rings below, the staging point of the outer system. */
    public static final Planet SATURN_ORBIT = new Planet("saturn_orbit", "saturn", true, SATURN_ORBIT_KEY, false, 0.0, 2, 0xE5CD94, "saturn", 9.5);
    /** Titan: amber haze over dark dunes and methane lakes; a thick, cold, unbreathable nitrogen atmosphere. */
    public static final Planet TITAN = new Planet("titan", "titan", false, TITAN_KEY, false, 0.14, 1, 0xD49A4A, "saturn", 9.5,
        EnumSet.of(Planet.Hazard.COLD, Planet.Hazard.DARK));
    /** Enceladus: blinding white ice, blue fissures and geysers; almost no gravity. */
    public static final Planet ENCELADUS = new Planet("enceladus", "enceladus", false, ENCELADUS_KEY, false, 0.05, 2, 0xF2F6F8, "saturn", 9.5,
        EnumSet.of(Planet.Hazard.COLD));

    // ---- Stage 5D: Halcyon. "au" is each world's distance from Halcyon itself (the interstellar crossing is a special
    // case in transfer/distanceKm/transitTicks, see interstellar()).
    /** Halcyon orbit: the system's staging point (stations, the way home), Viridia's green crescent below. */
    public static final Planet HALCYON_ORBIT = new Planet("halcyon_orbit", "halcyon", true, HALCYON_ORBIT_KEY, false, 0.0, 130, 0xF6C98A,
        Planets.HALCYON, 1.0);
    /** Viridia: breathable air, 0.9 g, an alien jungle of giant fungi and glowing undergrowth. Food, fibre and wood. */
    public static final Planet VIRIDIA = new Planet("viridia", "viridia", false, VIRIDIA_KEY, true, 0.9, 95, 0x3FB8A0, Planets.HALCYON, 1.0,
        EnumSet.noneOf(Planet.Hazard.class));
    /** Neridia: a warm ocean world of archipelagos and trenches under CO2-rich air; tides, deep minerals, methane seeps. */
    public static final Planet NERIDIA = new Planet("neridia", "neridia", false, NERIDIA_KEY, false, 1.1, 85, 0x2F78C8, Planets.HALCYON, 1.3,
        EnumSet.noneOf(Planet.Hazard.class));
    /** Aetheris: 0.3 g, floating islands over a luminous cloud sea with nothing beneath; constant strong winds. */
    public static final Planet AETHERIS = new Planet("aetheris", "aetheris", false, AETHERIS_KEY, false, 0.3, 125, 0xB9A6E8, Planets.HALCYON, 2.1,
        EnumSet.of(Planet.Hazard.COLD));
    /** Vulkar: a hot volcanic world of basalt plains and lava rivers under an ember haze; geothermal power, rhenium. */
    public static final Planet VULKAR = new Planet("vulkar", "vulkar", false, VULKAR_KEY, false, 0.75, 70, 0xC8462A, Planets.HALCYON, 0.45,
        EnumSet.of(Planet.Hazard.HEAT));

    // ---- Stage 6E: Elysian. "au" is each world's distance from the Elysian star (as for Halcyon).
    /** Elysian orbit: the system's staging point, Aurora's green-and-violet globe below, a colourful nebula overhead. */
    public static final Planet ELYSIAN_ORBIT = new Planet("elysian_orbit", "elysian", true, ELYSIAN_ORBIT_KEY, false, 0.0, 140, 0x9FE3FF,
        "elysian", 1.0);
    /** Zephyria: 0.55 g, great floating landmasses over deep valleys, waterfalls between the levels; thin, oxygen-poor
     *  air. Updraft power, aerolith, windglass and gossamer. */
    public static final Planet ZEPHYRIA = new Planet("zephyria", "zephyria", false, ZEPHYRIA_KEY, false, 0.55, 115, 0xF2B6CF, "elysian", 1.4,
        EnumSet.noneOf(Planet.Hazard.class));
    /** Aurora: breathable air (its forests make it), 0.85 g, glowing forests of enormous trees, colourful meadows,
     *  misty valleys, auroras every night. Medicine, food and wood. */
    public static final Planet AURORA = new Planet("aurora", "aurora", false, AURORA_KEY, true, 0.85, 75, 0x58D6A8, "elysian", 1.0,
        EnumSet.noneOf(Planet.Hazard.class));
    /** Pelagia: a warm tropical ocean of archipelagos, atolls, lagoons and reefs; humid, oxygen-poor air. Wave power,
     *  marine cultivation and the reef's compounds. */
    public static final Planet PELAGIA = new Planet("pelagia", "pelagia", false, PELAGIA_KEY, false, 0.95, 125, 0x2CC8D2, "elysian", 0.7,
        EnumSet.noneOf(Planet.Hazard.class));
    // ---- Stage 6G: Nyx, a dim violet star. Little light reaches its worlds: solar panels are weak everywhere here.
    /** Nyx orbit: the staging point of the Nyx system, above Noctis' dark globe with its glowing valleys. */
    public static final Planet NYX_ORBIT = new Planet("nyx_orbit", "noctis", true, NYX_ORBIT_KEY, false, 0.0, 40, 0xB8A8FF,
        "nyx", 1.0);
    /** Noctis: a dark world of bioluminescent forests, glowing fungi, luminous lakes and deep valleys; 0.85 g. */
    public static final Planet NOCTIS = new Planet("noctis", "noctis", false, NOCTIS_KEY, false, 0.85, 10, 0x4B3A8C, "nyx", 0.8,
        EnumSet.of(Planet.Hazard.DARK));
    /** Glacius: an enormous frozen world of ice mountains, ice caves and rare geothermal vales; 1.05 g, deep cold. */
    public static final Planet GLACIUS = new Planet("glacius", "glacius", false, GLACIUS_KEY, false, 1.05, 20, 0xCFE6F5, "nyx", 1.6,
        EnumSet.of(Planet.Hazard.COLD));
    /** Umbra: an airless dark world of rift valleys, floating rocks and bounded gravity wells; 0.55 g. */
    public static final Planet UMBRA = new Planet("umbra", "umbra", false, UMBRA_KEY, false, 0.55, 15, 0x3A3346, "nyx", 2.4,
        EnumSet.of(Planet.Hazard.DARK));

    /** Order matters: the first six index the Stage 1–3 fuel and distance tables. */
    public static final List<Planet> ALL = List.of(EARTH, EARTH_ORBIT, MOON, LUNAR_ORBIT, MARS, MARS_ORBIT,
        MERCURY, VENUS, ASTEROID_BELT, JUPITER_ORBIT, EUROPA, SATURN_ORBIT, TITAN, ENCELADUS,
        HALCYON_ORBIT, VIRIDIA, NERIDIA, AETHERIS, VULKAR,
        ELYSIAN_ORBIT, ZEPHYRIA, AURORA, PELAGIA,
        // ---- Stage 6F: the Obsidian system (com.starhaven.obsidian.ObsidianPlanets) ----
        com.starhaven.obsidian.ObsidianPlanets.OBSIDIAN_ORBIT, com.starhaven.obsidian.ObsidianPlanets.FERRUS,
        com.starhaven.obsidian.ObsidianPlanets.TEMPEST, com.starhaven.obsidian.ObsidianPlanets.INFERNUM,
        // Stage 6G: Nyx
        NYX_ORBIT, NOCTIS, GLACIUS, UMBRA,
        // ---- Stage 6H: the deep-space places (com.starhaven.deepspace.DeepSpacePlaces; listed once discovered) ----
        com.starhaven.deepspace.DeepSpacePlaces.DERELICT_FIELD, com.starhaven.deepspace.DeepSpacePlaces.ABANDONED_STATION,
        com.starhaven.deepspace.DeepSpacePlaces.ELYSIAN_DERELICT, com.starhaven.deepspace.DeepSpacePlaces.EMBER_NEBULA,
        com.starhaven.deepspace.DeepSpacePlaces.EREBUS);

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

    /** The surface below an orbit (or the place itself for a surface). Gas giants have none: their largest
     *  landable moon stands in (a ship that cannot dock in Jupiter orbit comes down on Europa). */
    public static Planet surfaceOf(Planet p) {
        if (p == JUPITER_ORBIT) return EUROPA;
        if (p == SATURN_ORBIT) return TITAN;
        if (p == HALCYON_ORBIT) return VIRIDIA;
        if (p == ELYSIAN_ORBIT) return AURORA;
        return ALL.stream().filter(q -> !q.orbit() && q.body().equals(p.body())).findFirst().orElse(EARTH);
    }

    /** The orbit around a body (moons of a gas giant use the giant's orbit, the system's staging point). */
    public static Planet orbitOf(Planet p) {
        Optional<Planet> own = ALL.stream().filter(q -> q.orbit() && q.body().equals(p.body())).findFirst();
        if (own.isPresent()) return own.get();
        return ALL.stream().filter(q -> q.orbit() && q.system().equals(p.system())).findFirst().orElse(EARTH_ORBIT);
    }

    /** The places of the same planetary system. */
    public static List<Planet> inSystem(String system) {
        return ALL.stream().filter(p -> p.system().equals(system)).toList();
    }

    public static boolean has(Level level, Planet.Hazard hazard) {
        return of(level.dimension()).map(p -> p.has(hazard)).orElse(false);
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
        int a = index(from), b = index(to);
        if (a < FUEL.length && b < FUEL.length) return FUEL[a][b];
        if (a == b) return -1;
        return climb(from) + transfer(from, to) + descent(to);
    }

    /** Leaving a surface for open space (an orbit costs nothing to leave). Thick or heavy worlds cost more. */
    static int climb(Planet p) {
        if (p.orbit()) return 0;
        return switch (p.id()) {
            case "earth" -> 400;
            case "moon" -> 120;
            case "mars" -> 450;
            case "mercury" -> 300;
            case "venus" -> 1600;      // thick atmosphere, nearly Earth's gravity
            case "asteroid_belt" -> 20;
            case "europa" -> 110;
            case "titan" -> 260;       // thick air, low gravity
            case "enceladus" -> 30;
            case "viridia" -> 380;     // nearly Earth's gravity, thick air
            case "neridia" -> 440;
            case "aetheris" -> 90;     // low gravity, launch from an island edge
            case "vulkar" -> 300;
            case "zephyria" -> 160;    // low gravity, thin air
            case "aurora" -> 330;
            case "pelagia" -> 400;     // nearly Earth's gravity, thick humid air
            // Stage 6F: Obsidian (ObsidianPlanets.climb)
            case "ferrus", "tempest", "infernum" -> com.starhaven.obsidian.ObsidianPlanets.climb(p.id());
            // Stage 6G: Nyx
            case "noctis" -> 340;
            case "glacius" -> 460;     // a heavy world
            case "umbra" -> 160;       // low gravity, no air
            default -> 200;
        };
    }

    /** Coming down onto a surface (aerobraking makes atmospheric worlds cheap — with a Heat Shield). */
    static int descent(Planet p) {
        if (p.orbit()) return 0;
        return switch (p.id()) {
            case "earth" -> 120;
            case "moon" -> 80;
            case "mars" -> 250;
            case "mercury" -> 220;
            case "venus" -> 180;
            case "asteroid_belt" -> 20;
            case "europa" -> 90;
            case "titan" -> 70;
            case "enceladus" -> 30;
            case "viridia" -> 110;
            case "neridia" -> 120;
            case "aetheris" -> 60;
            case "vulkar" -> 170;
            case "zephyria" -> 70;
            case "aurora" -> 100;
            case "pelagia" -> 120;
            // Stage 6F: Obsidian (ObsidianPlanets.descent)
            case "ferrus", "tempest", "infernum" -> com.starhaven.obsidian.ObsidianPlanets.descent(p.id());
            // Stage 6G: Nyx (thin cold air on Glacius gives little braking; Umbra has none)
            case "noctis" -> 110;
            case "glacius" -> 160;
            case "umbra" -> 140;
            default -> 150;
        };
    }

    /**
     * Between systems: the farther apart two orbits are around the Sun, the more the transfer costs (a gentle curve,
     * so the outer planets are reachable with staging rather than impossible). Inside one system: a short hop.
     */
    static int transfer(Planet from, Planet to) {
        if (interstellar(from, to)) return interstellarFuel(from, to);
        if (from.system().equals(to.system())) return 160;
        double d = Math.abs(Math.log(to.au()) - Math.log(from.au()));
        return (int) Math.round(700 + 1900 * d);
    }

    public static long distanceKm(Planet from, Planet to) {
        int a = index(from), b = index(to);
        if (a < DISTANCE_KM.length && b < DISTANCE_KM.length) return DISTANCE_KM[a][b];
        if (interstellar(from, to)) return interstellarKm(from, to);
        if (from.system().equals(to.system())) {
            return from.body().equals(to.body()) ? 300 : moonDistanceKm(from.body()) + moonDistanceKm(to.body());
        }
        return Math.round(Math.abs(to.au() - from.au()) * 149_600_000L);
    }

    /** Distance of a moon from its planet (0 for the planet itself). */
    private static long moonDistanceKm(String body) {
        return switch (body) {
            case "moon" -> 384_400;
            case "europa" -> 671_000;
            case "titan" -> 1_222_000;
            case "enceladus" -> 238_000;
            // Halcyon's worlds from their star (sister planets: the sum is the far-side distance, an upper bound)
            case "vulkar" -> 67_000_000;
            case "viridia" -> 150_000_000;
            case "neridia" -> 195_000_000;
            case "aetheris" -> 314_000_000;
            // Elysian's worlds from their star
            case "pelagia" -> 104_000_000;
            case "aurora" -> 150_000_000;
            case "zephyria" -> 210_000_000;
            // Stage 6F: Obsidian's worlds from their star
            case "ferrus", "tempest", "infernum" -> com.starhaven.obsidian.ObsidianPlanets.starDistanceKm(body);
            // Stage 6G: Nyx's worlds from their star
            case "noctis" -> 120_000_000;
            case "glacius" -> 240_000_000;
            case "umbra" -> 360_000_000;
            // Stage 6H: deep-space places from their star
            case "tarrow", "corvane", "ember_nebula", "erebus" -> com.starhaven.deepspace.DeepSpacePlaces.starDistanceKm(body);
            default -> 0;
        };
    }

    /** Stage 5: the first other star. Its planets carry this system id; everything else is the Sun's. */
    public static final String HALCYON = "halcyon";
    /** The jump to Halcyon: 20 minutes with a standard drive, 2,400 base fuel, 40 light years. Every other crossing
     *  scales from this one by its distance in light years (see {@link #interstellarTicks}). */
    public static final int INTERSTELLAR_TICKS = 20 * 60 * 20, INTERSTELLAR_FUEL = 2400;
    public static final long INTERSTELLAR_KM = 40L * 9_460_730_472_580L;
    public static final double HALCYON_LY = 40.0;
    private static final long KM_PER_LY = 9_460_730_472_580L;

    /**
     * Stage 6: a star system on the galaxy map. Planets name their star through {@link Planet#system()}: a planet whose
     * system is a star id belongs to that star, everything else (earth, mars, jupiter...) to the Sun.
     *
     * @param x,y position on the galactic plane in light years, the Sun at the origin
     */
    public record Star(String id, double x, double y, int colour) {
        public double lightYearsTo(Star o) {
            return Math.hypot(x - o.x, y - o.y);
        }

        public net.minecraft.network.chat.Component displayName() {
            return net.minecraft.network.chat.Component.translatable("star.starhaven." + id);
        }
    }

    public static final Star SOL = new Star("sol", 0, 0, 0xFFF1C8);
    /** 40 ly from the Sun (unchanged from Stage 5). */
    public static final Star HALCYON_STAR = new Star(HALCYON, 34.64, 20.0, 0xF6C98A);
    public static final Star ELYSIAN_STAR = new Star("elysian", 58.0, 62.0, 0x9FE3FF);
    public static final Star OBSIDIAN_STAR = new Star("obsidian", 86.0, -14.0, 0xFF8A4A);
    public static final Star NYX_STAR = new Star("nyx", -32.0, 108.0, 0xB8A8FF);
    public static final List<Star> STARS = List.of(SOL, HALCYON_STAR, ELYSIAN_STAR, OBSIDIAN_STAR, NYX_STAR);

    public static Optional<Star> starById(String id) {
        return STARS.stream().filter(s -> s.id().equals(id)).findFirst();
    }

    /** The star a place belongs to. */
    public static Star star(Planet p) {
        return starById(p.system()).orElse(SOL);
    }

    /** The places around a star. */
    public static List<Planet> aroundStar(Star s) {
        return ALL.stream().filter(p -> star(p).equals(s)).toList();
    }

    /** Whether a journey crosses between two stars. */
    public static boolean interstellar(Planet from, Planet to) {
        return !star(from).equals(star(to));
    }

    public static double lightYears(Planet from, Planet to) {
        return star(from).lightYearsTo(star(to));
    }

    /** Standard-drive crossing time: 20 min for Halcyon's 40 ly, growing gently with distance (~28 min at 85 ly). */
    public static int interstellarTicks(Planet from, Planet to) {
        return (int) Math.round(INTERSTELLAR_TICKS * Math.pow(lightYears(from, to) / HALCYON_LY, 0.45));
    }

    /** Base crossing fuel: 2,400 for Halcyon, growing with the square root of the distance. */
    public static int interstellarFuel(Planet from, Planet to) {
        return (int) Math.round(INTERSTELLAR_FUEL * Math.sqrt(lightYears(from, to) / HALCYON_LY));
    }

    /** Stage 6D (galaxy map): {@link #interstellarTicks(Planet, Planet)} between two stars, also for stars with no places yet. */
    public static int interstellarTicks(Star from, Star to) {
        return (int) Math.round(INTERSTELLAR_TICKS * Math.pow(from.lightYearsTo(to) / HALCYON_LY, 0.45));
    }

    /** Stage 6D (galaxy map): {@link #interstellarFuel(Planet, Planet)} between two stars. */
    public static int interstellarFuel(Star from, Star to) {
        return (int) Math.round(INTERSTELLAR_FUEL * Math.sqrt(from.lightYearsTo(to) / HALCYON_LY));
    }

    public static long interstellarKm(Planet from, Planet to) {
        return Math.round(lightYears(from, to) * KM_PER_LY);
    }

    /**
     * Journey time at standard (chemical) engines, in ticks — gameplay-balanced, not astronomical. Stage 6D
     * (propulsion) splits it into a <i>phase</i> part (climb out and approach) and a <i>cruise</i> part (deep space),
     * because engines act on them differently ({@code com.starhaven.propulsion.Propulsion}):
     * <ul>
     *   <li>same body (surface ↔ its orbit) 20 s; within a planetary system (Earth ↔ Moon 60 s; a giant ↔ its moons, moon
     *       to moon, and the worlds of another star among themselves 45 s): all phase;</li>
     *   <li>between planets: 40 s phase + a cruise of 200 s × Δau^0.55 (Earth → Mars 3 min, → Jupiter 8 min, → Saturn
     *       11.5 min). It grows with the distance the navigation computer shows (Stage 5 used the log of the ratio, which
     *       made Mars → Mercury take longer than Mars → Jupiter);</li>
     *   <li>between stars: all cruise, {@link #interstellarTicks}.</li>
     * </ul>
     * Engines and the server's {@code travel.time_percent} adjust it in {@code Travel.ticks}.
     */
    public static int transitTicks(Planet from, Planet to) {
        if (interstellar(from, to)) return interstellarTicks(from, to);
        if (from.body().equals(to.body())) return 20 * 20;
        if (from.system().equals(to.system())) return from.system().equals("earth") ? 60 * 20 : 45 * 20;
        return INTERPLANETARY_PHASE_TICKS + cruiseTicks(from, to);
    }

    /** Climb-out and approach of a journey between planets at standard engines (the rest is cruise). */
    public static final int INTERPLANETARY_PHASE_TICKS = 40 * 20;

    /**
     * The deep-space cruise part of {@link #transitTicks} at standard engines: between planets 200 s × Δau^0.55, between
     * stars the whole crossing, within one planetary system none.
     */
    public static int cruiseTicks(Planet from, Planet to) {
        if (interstellar(from, to)) return interstellarTicks(from, to);
        if (from.body().equals(to.body()) || from.system().equals(to.system())) return 0;
        return (int) Math.round(200 * 20 * Math.pow(Math.abs(to.au() - from.au()), 0.55));
    }
}

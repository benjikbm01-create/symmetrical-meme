package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.destination.DestinationSites;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.registry.ModItems;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Stage 4 worlds, sampled from their real noise settings with a seed (the GameTest server does not load the datapack
 * dimensions themselves; WorldSelfTest phase 7 visits each one for real): every surface has sane, varied heights,
 * Europa has an ocean under its shell, Titan its lakes, the belt its rocks; generation stays cheap; routes need what
 * the navigation computer says they need.
 */
public final class Stage4WorldGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static DensityFunction density(GameTestHelper h, String world) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Starhaven.id(world)));
        RandomState rs = RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), 987654321L);
        return rs.router().finalDensity();
    }

    private static int surface(DensityFunction fd, int x, int z) {
        for (int y = 200; y > -60; y--) {
            if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) return y;
        }
        return -64;
    }

    private static double msPerChunk(DensityFunction fd) {
        long t0 = System.nanoTime();
        double sink = 0;
        for (int c = 0; c < 4; c++) for (int bx = 0; bx < 16; bx += 4) for (int bz = 0; bz < 16; bz += 4) for (int y = -60; y < 200; y += 8) {
            sink += fd.compute(new DensityFunction.SinglePointContext(5000 + c * 16 + bx, y, 5000 + bz));
        }
        // 16 of 256 columns and every 8th of 4 rows: scale to a whole chunk at the noise cell resolution (4x8)
        return (System.nanoTime() - t0) / 1e6 / 4 * (sink == 12345.678 ? 1 : 1);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void surfacesHaveSaneVariedHeights(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : new String[]{"mercury", "venus", "europa", "titan", "enceladus"}) {
            DensityFunction fd = density(h, world);
            int n = 0, below62 = 0;
            java.util.List<Integer> ys = new java.util.ArrayList<>();
            for (int gx = -6; gx < 6; gx++) {
                for (int gz = -6; gz < 6; gz++) {
                    int y = surface(fd, gx * 97 + 11, gz * 89 + 5);
                    ys.add(y);
                    if (y < 62) below62++;
                    n++;
                }
            }
            java.util.Collections.sort(ys);
            // 5th..95th percentile: Europa's open leads drop to the sea floor, which is right but not "the surface"
            int lo = ys.get(n / 20), hi = ys.get(n - 1 - n / 20);
            double ms = msPerChunk(fd);
            report.append(world).append(' ').append(lo).append("..").append(hi).append(" below62=").append(below62).append('/').append(n)
                .append(String.format(" %.2fms", ms)).append("; ");
            check(lo > 0 && hi < 190, world + " surface within the world: " + lo + ".." + hi);
            check(hi - lo >= 10, world + " terrain varies: " + lo + ".." + hi);
            check(ms < 40, world + " density cost " + ms + " ms per sampled chunk");
            if (world.equals("titan")) check(below62 > 0 && below62 < n / 2, "Titan has methane lakes, but is not all lake: " + below62 + "/" + n);
        }
        Starhaven.LOG.info("[gametest] Stage 4 surfaces: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void europaHasAnOceanUnderTheIce(GameTestHelper h) {
        DensityFunction fd = density(h, "europa");
        int columns = 0, ocean = 0, openCracks = 0;
        for (int gx = -8; gx < 8; gx++) {
            for (int gz = -8; gz < 8; gz++) {
                int x = gx * 61 + 3, z = gz * 67 + 9;
                columns++;
                // water column: open below the sea level (46) for at least 15 blocks above the sea floor
                int open = 0;
                for (int y = -20; y < 46; y++) if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) <= 0) open++;
                if (open >= 15) ocean++;
                boolean shellOpen = true;
                for (int y = 46; y < 80; y++) if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) { shellOpen = false; break; }
                if (shellOpen) openCracks++;
            }
        }
        Starhaven.LOG.info("[gametest] Europa: ocean under {}/{} columns, open to the sky in {}", ocean, columns, openCracks);
        check(ocean >= columns * 8 / 10, "a substantial ocean under the ice: " + ocean + "/" + columns);
        check(openCracks < columns / 4, "the shell mostly holds: " + openCracks + "/" + columns);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void asteroidBeltHasRocksAndAHomeAsteroid(GameTestHelper h) {
        DensityFunction fd = density(h, "asteroid_belt");
        check(fd.compute(new DensityFunction.SinglePointContext(0, 90, 0)) > 0, "the home asteroid sits at the origin");
        int solid = 0, n = 0;
        for (int x = -200; x < 200; x += 9) for (int y = 20; y < 220; y += 9) for (int z = -200; z < 200; z += 9) {
            n++;
            if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) solid++;
        }
        Starhaven.LOG.info("[gametest] belt: {} of {} samples are rock", solid, n);
        check(solid > n / 200 && solid < n / 5, "drifting rocks, mostly empty space: " + solid + "/" + n);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void routesNeedTheRightUpgrades(GameTestHelper h) {
        var server = h.getLevel().getServer();
        SimpleContainer bare = new SimpleContainer(3);
        ShipStats kestrel = ShipStats.of(ShipClass.KESTREL, bare);
        var opts = Travel.options(server, new Travel.Ship(kestrel, Planets.MARS_ORBIT, 2400, 100, true, -1, true));
        var mercury = opts.stream().filter(o -> o.planet().equals("mercury")).findFirst().orElseThrow();
        check(mercury.problem() != null && mercury.problem().getString().contains("Thermal"), "Mercury needs Thermal Shielding: " + mercury.problem());
        var jupiter = opts.stream().filter(o -> o.planet().equals("jupiter_orbit") && o.kind() == Travel.Kind.NEW_STATION).findFirst().orElseThrow();
        check(jupiter.problem() != null, "Jupiter needs the Deep-Space Drive");
        var belt = opts.stream().filter(o -> o.planet().equals("asteroid_belt")).findFirst().orElseThrow();
        check(belt.fuel() > 0 && belt.fuel() < 2400, "the belt is reachable from Mars orbit with a Kestrel: " + belt.fuel() + " fuel");
        SimpleContainer outer = new SimpleContainer(3);
        outer.setItem(0, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
        outer.setItem(1, new ItemStack(ModItems.UPGRADE_RADIATION_SHIELDING));
        outer.setItem(2, new ItemStack(ModItems.UPGRADE_FUEL_POD));
        ShipStats far = ShipStats.of(ShipClass.KESTREL, outer);
        var farOpts = Travel.options(server, new Travel.Ship(far, Planets.ASTEROID_BELT, 3600, 100, true, -1, true));
        var jup = farOpts.stream().filter(o -> o.planet().equals("jupiter_orbit") && o.kind() == Travel.Kind.NEW_STATION).findFirst().orElseThrow();
        check(jup.problem() == null, "with drive, shielding and a fuel pod, Jupiter is in reach from the belt: " + jup.problem() + " (" + jup.fuel() + ")");
        int toSaturnDirect = far.fuelCost(Planets.EARTH_ORBIT, Planets.SATURN_ORBIT), staged = far.fuelCost(Planets.JUPITER_ORBIT, Planets.SATURN_ORBIT);
        check(staged < toSaturnDirect, "staging through Jupiter is cheaper than going direct: " + staged + " < " + toSaturnDirect);
        int saturn = Travel.ticks(Planets.EARTH_ORBIT, Planets.SATURN_ORBIT);
        check(saturn >= 8 * 60 * 20 && saturn <= 12 * 60 * 20, "Saturn is a long journey (8–12 min at standard engines): " + saturn);
        // moons are short hops from their giant's orbit
        check(far.fuelCost(Planets.SATURN_ORBIT, Planets.TITAN) < 600 && far.fuelCost(Planets.JUPITER_ORBIT, Planets.EUROPA) < 600, "moon hops are cheap");
        for (Planet p : Planets.ALL) check(Planets.orbitOf(p).orbit(), p.id() + " has an orbit to stage through");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyDestinationHasASiteNearTheOrigin(GameTestHelper h) {
        for (SiteKind kind : new SiteKind[]{SiteKind.HELIOS, SiteKind.VENERA, SiteKind.PROSPECTOR, SiteKind.MAGNETOSPHERE, SiteKind.ABYSSAL,
                SiteKind.RING_BUOY, SiteKind.METHANE_RIG, SiteKind.PLUME}) {
            var s = DestinationSites.siteOf(4242L, kind, 0, 0);
            double d = Math.hypot(s.x(), s.z());
            check(d > 60 && d < 300, kind + " site near the origin but not on it: " + (int) d);
            var far = DestinationSites.nearest(4242L, kind, 2000, -1500);
            check(Math.hypot(far.x() - 2000, far.z() + 1500) < DestinationSites.cell(kind) * 1.5, kind + " site within a cell or so anywhere");
        }
        h.succeed();
    }

    /**
     * The site near the origin is built wherever it lies, also at negative x or z (inside a neighbouring cell's area),
     * and every other cell's site is still built in its own chunk. Over 250 seeds × 8 destinations, against the Stage 4
     * rule (only the chunk's own cell looked up), which built the origin site only in the +x/+z quarter.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void originSiteIsBuiltWhereverItLies(GameTestHelper h) {
        int total = 0, negative = 0, oldRuleBuilt = 0;
        for (SiteKind kind : new SiteKind[]{SiteKind.HELIOS, SiteKind.VENERA, SiteKind.PROSPECTOR, SiteKind.MAGNETOSPHERE, SiteKind.ABYSSAL,
                SiteKind.RING_BUOY, SiteKind.METHANE_RIG, SiteKind.PLUME}) {
            int cell = DestinationSites.cell(kind);
            for (long seed = 0; seed < 250; seed++) {
                long sd = seed * 0x9E3779B97F4A7C15L + 20261203L;
                var origin = DestinationSites.siteOf(sd, kind, 0, 0);
                int ocx = Math.floorDiv(origin.x(), 16), ocz = Math.floorDiv(origin.z(), 16);
                total++;
                if (origin.x() < 0 || origin.z() < 0) negative++;
                check(origin.equals(DestinationSites.siteIn(sd, kind, ocx, ocz)),
                    kind + " seed " + sd + ": the origin site at " + origin.x() + ", " + origin.z() + " is built in its chunk");
                if (origin.equals(DestinationSites.siteOf(sd, kind, Math.floorDiv(origin.x(), cell), Math.floorDiv(origin.z(), cell)))) oldRuleBuilt++;
                // the cells around: each one's own site is built in its chunk, unless the origin site took that very chunk
                for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) {
                    if (cx == 0 && cz == 0) continue;
                    var s = DestinationSites.siteOf(sd, kind, cx, cz);
                    check(Math.floorDiv(s.x(), cell) == cx && Math.floorDiv(s.z(), cell) == cz, kind + " cell " + cx + "," + cz + ": its site stays inside it");
                    int scx = Math.floorDiv(s.x(), 16), scz = Math.floorDiv(s.z(), 16);
                    if (scx == ocx && scz == ocz) continue;
                    check(s.equals(DestinationSites.siteIn(sd, kind, scx, scz)), kind + " seed " + sd + ": cell " + cx + "," + cz + "'s site is built");
                }
            }
        }
        Starhaven.LOG.info("[sites-test] origin sites: {} checked, {} at negative x or z (all built); the Stage 4 rule would have built {}",
            total, negative, oldRuleBuilt);
        check(negative > total / 2, "most origin sites lie at negative x or z, so this test means something: " + negative + "/" + total);
        h.succeed();
    }
}

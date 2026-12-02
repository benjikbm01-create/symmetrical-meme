package com.starhaven.test;

import com.starhaven.propulsion.EngineSheet;
import com.starhaven.propulsion.Propulsion;
import com.starhaven.propulsion.PropulsionContent;
import com.starhaven.propulsion.RoutePlan;
import com.starhaven.space.Destination;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Stage 6D (propulsion): every engine's effect on journey time and fuel per ship class, the Stage 2–5 modules keeping
 * exactly their effects, compatibility refusals, drive charges that leave the battery (and only that), durations that
 * grow with distance for every engine set, multi-stop plan sums, and the documented balance table. Times are checked
 * with {@link Propulsion#ticks} at 100 % (the server's time scale is a plain factor on top, see {@link Travel#ticks}).
 */
public final class PropulsionGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static ShipStats stats(ShipClass c, Upgrade... u) {
        Set<Upgrade> set = EnumSet.noneOf(Upgrade.class);
        set.addAll(List.of(u));
        return new ShipStats(c, set);
    }

    private static int t(Planet a, Planet b, ShipStats s) {
        return Propulsion.ticks(a, b, s, 100);
    }

    private static String key(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents tc ? tc.getKey() : String.valueOf(c);
    }

    /** Every place that is not an interior, for exhaustive checks. */
    private static List<Planet> places() {
        return Planets.ALL;
    }

    // ------------------------------------------------------------------ the old rules, copied from Stage 5 (the reference)

    private static int oldFuel(ShipStats s, Planet from, Planet to) {
        int base = Planets.fuelCost(from, to);
        if (base < 0) return -1;
        double factor = s.ship().fuelFactor * (s.has(Upgrade.EFFICIENT_ENGINE) ? 0.8 : 1.0);
        if (Planets.interstellar(from, to)) {
            if (s.has(Upgrade.INTERSTELLAR_DRIVE)) factor *= 0.4;
        } else if (s.has(Upgrade.DEEP_SPACE_DRIVE) && !from.system().equals(to.system())) factor *= 0.75;
        return (int) Math.ceil(base * factor - 1e-6);
    }

    private static double oldTimeFactor(ShipStats s, Planet from, Planet to) {
        if (Planets.interstellar(from, to)) return s.has(Upgrade.ION_DRIVE) ? 0.8 : 1.0;
        if (s.has(Upgrade.ION_DRIVE)) return 0.55;
        if (s.has(Upgrade.DEEP_SPACE_DRIVE) && !from.system().equals(to.system())) return 0.75;
        return 1.0;
    }

    /** The Stage 2–5 engine modules on every class they fit, every combination, every route: fuel identical, time factor identical. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void existingEnginesKeepTheirEffects(GameTestHelper h) {
        Upgrade[] old = {Upgrade.EFFICIENT_ENGINE, Upgrade.DEEP_SPACE_DRIVE, Upgrade.ION_DRIVE, Upgrade.INTERSTELLAR_DRIVE};
        int pairs = 0;
        for (ShipClass c : ShipClass.values()) {
            for (int mask = 0; mask < 16; mask++) {
                Set<Upgrade> set = EnumSet.noneOf(Upgrade.class);
                for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0 && old[i].fits(c)) set.add(old[i]);
                ShipStats s = new ShipStats(c, set);
                for (Planet a : places()) {
                    for (Planet b : places()) {
                        if (a.equals(b)) continue;
                        check(s.fuelCost(a, b) == oldFuel(s, a, b), c.id() + " " + set + " " + a.id() + "→" + b.id() + ": fuel "
                            + s.fuelCost(a, b) + " vs Stage 5 " + oldFuel(s, a, b));
                        int std = t(a, b, null);
                        long expect = Math.max(60, Math.round(std * oldTimeFactor(s, a, b)));
                        check(Math.abs(t(a, b, s) - expect) <= 1, c.id() + " " + set + " " + a.id() + "→" + b.id() + ": " + t(a, b, s)
                            + " ticks vs " + expect);
                        pairs++;
                    }
                }
            }
        }
        h.succeed();
        com.starhaven.Starhaven.LOG.info("[propulsion-test] {} class/module/route combinations keep their Stage 5 effects", pairs);
    }

    /** Each engine's own effect on time and fuel, per class that takes it (and what it leaves alone). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyEngineChangesTicksAndFuelAsDocumented(GameTestHelper h) {
        Planet eo = Planets.EARTH_ORBIT, mars = Planets.MARS_ORBIT, saturn = Planets.SATURN_ORBIT, moon = Planets.LUNAR_ORBIT,
            halcyon = Planets.HALCYON_ORBIT;
        for (ShipClass c : ShipClass.values()) {
            ShipStats bare = stats(c);
            // Efficient Engine: fuel ×0.8 everywhere, time unchanged
            if (Upgrade.EFFICIENT_ENGINE.fits(c)) {
                ShipStats e = stats(c, Upgrade.EFFICIENT_ENGINE);
                check(t(eo, mars, e) == t(eo, mars, bare), c.id() + ": efficient engine does not change time");
                check(e.fuelCost(eo, moon) == (int) Math.ceil(Planets.fuelCost(eo, moon) * c.fuelFactor * 0.8 - 1e-6), c.id() + ": efficient −20 %");
            }
            // Ion Drive: ×0.55 on hops and between planets, ×0.8 between stars; fuel unchanged
            ShipStats ion = stats(c, Upgrade.ION_DRIVE, Upgrade.INTERSTELLAR_DRIVE);
            check(Math.abs(t(eo, moon, ion) - Math.round(t(eo, moon, bare) * 0.55)) <= 1, c.id() + ": ion on a hop");
            check(Math.abs(t(eo, mars, ion) - Math.round(t(eo, mars, bare) * 0.55)) <= 1, c.id() + ": ion between planets");
            check(Math.abs(t(eo, halcyon, ion) - Math.round(t(eo, halcyon, bare) * 0.8)) <= 1, c.id() + ": ion between stars");
            check(stats(c, Upgrade.ION_DRIVE).fuelCost(eo, mars) == bare.fuelCost(eo, mars), c.id() + ": ion costs no fuel");
            // Deep-Space Drive: ×0.75 time and fuel between planets only
            ShipStats deep = stats(c, Upgrade.DEEP_SPACE_DRIVE);
            check(t(eo, moon, deep) == t(eo, moon, bare), c.id() + ": deep-space drive does nothing on a hop");
            check(Math.abs(t(eo, mars, deep) - Math.round(t(eo, mars, bare) * 0.75)) <= 1, c.id() + ": deep-space −25 % time");
            // Fusion Drive: phase unchanged + cruise ×0.35; +250 ignition × factor (+ containment as fuel without a battery)
            ShipStats fusion = stats(c, Upgrade.FUSION_DRIVE);
            int phase = Planets.transitTicks(eo, mars) - Planets.cruiseTicks(eo, mars);
            check(Math.abs(t(eo, mars, fusion) - Math.round(phase + Planets.cruiseTicks(eo, mars) * 0.35)) <= 1, c.id() + ": fusion cruise ×0.35");
            check(t(eo, moon, fusion) == t(eo, moon, bare), c.id() + ": fusion never lit on a hop");
            check(fusion.fuelCost(eo, moon) == bare.fuelCost(eo, moon), c.id() + ": no ignition on a hop");
            int charge = (int) Math.round(Propulsion.fusionPower(c) * Planets.cruiseTicks(eo, saturn) * 0.35 / 20.0);
            int extra = (int) Math.ceil(250 * c.fuelFactor - 1e-6) + (c.energyCapacity > 0 ? 0 : (charge + 199) / 200);
            check(fusion.fuelCost(eo, saturn) == bare.fuelCost(eo, saturn) + extra, c.id() + ": fusion fuel " + fusion.fuelCost(eo, saturn)
                + " = " + bare.fuelCost(eo, saturn) + " + " + extra);
            check(Propulsion.batteryEnergy(fusion, eo, saturn) == (c.energyCapacity > 0 ? charge : 0), c.id() + ": containment charge");
            check(t(eo, halcyon, fusion) == t(eo, halcyon, bare), c.id() + ": fusion does nothing between stars");
            // Fold Drive Mk II: ×0.65 time, ×0.3 fuel between stars; nothing inside a system
            ShipStats fold = stats(c, Upgrade.FOLD_DRIVE);
            check(Math.abs(t(eo, halcyon, fold) - Math.round(t(eo, halcyon, bare) * 0.65)) <= 1, c.id() + ": fold ×0.65");
            check(fold.fuelCost(eo, halcyon) == (int) Math.ceil(Planets.fuelCost(eo, halcyon) * c.fuelFactor * 0.3 - 1e-6), c.id() + ": fold ×0.3 fuel");
            check(t(eo, mars, fold) == t(eo, mars, bare) && fold.fuelCost(eo, mars) == bare.fuelCost(eo, mars), c.id() + ": fold does nothing in-system");
            check(Propulsion.batteryEnergy(fold, eo, halcyon) == (c.energyCapacity > 0
                ? (int) Math.round(Propulsion.foldEnergyPerLy(c) * Planets.lightYears(eo, halcyon)) : 0), c.id() + ": fold charge per ly");
            // the fastest engine per part: fusion + ion between planets is faster than either
            ShipStats both = stats(c, Upgrade.FUSION_DRIVE, Upgrade.ION_DRIVE);
            check(t(eo, mars, both) < t(eo, mars, fusion) && t(eo, mars, both) < t(eo, mars, stats(c, Upgrade.ION_DRIVE)), c.id() + ": phase on ion, cruise on fusion");
        }
        h.succeed();
    }

    /** Who takes what: fusion only on the Wayfarer, Condor and Odyssey; the Fold Drive Mk II only on vessels. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void compatibilityRefusals(GameTestHelper h) {
        check(Upgrade.FUSION_DRIVE.fits(ShipClass.WAYFARER) && Upgrade.FUSION_DRIVE.fits(ShipClass.CONDOR) && Upgrade.FUSION_DRIVE.fits(ShipClass.ODYSSEY),
            "fusion fits Wayfarer, Condor, Odyssey");
        check(!Upgrade.FUSION_DRIVE.fits(ShipClass.SKYLARK) && !Upgrade.FUSION_DRIVE.fits(ShipClass.KESTREL), "no fusion on a Skylark or Kestrel");
        check(Upgrade.FOLD_DRIVE.fits(ShipClass.WAYFARER) && Upgrade.FOLD_DRIVE.fits(ShipClass.ODYSSEY) && !Upgrade.FOLD_DRIVE.fits(ShipClass.CONDOR),
            "fold drive: vessels only");
        check(Upgrade.ION_DRIVE.fits(ShipClass.SKYLARK) && Upgrade.ION_DRIVE.fits(ShipClass.ODYSSEY), "the ion drive stays for all");
        // a module that does not fit is ignored even if it sits in a slot (old saves, creative)
        SimpleContainer slots = new SimpleContainer(3);
        slots.setItem(0, new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE));
        slots.setItem(1, new ItemStack(PropulsionContent.UPGRADE_FOLD_DRIVE));
        ShipStats kestrel = ShipStats.of(ShipClass.KESTREL, slots);
        check(!kestrel.has(Upgrade.FUSION_DRIVE) && !kestrel.has(Upgrade.FOLD_DRIVE), "a Kestrel ignores both");
        check(Upgrade.of(new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE)) == Upgrade.FUSION_DRIVE, "fusion item wired");
        // between stars: a shuttle never; a vessel with only the Mk II has a star drive (no "needs the Interstellar Drive")
        Travel.Ship condor = new Travel.Ship(stats(ShipClass.CONDOR, Upgrade.FUSION_DRIVE), Planets.EARTH_ORBIT, 3200, 100, false, -1, true);
        check(key(Travel.routeProblem(condor, Planets.HALCYON_ORBIT, Travel.Kind.DOCK, 100)).equals("nav.starhaven.interstellar_vessel"), "no shuttle crosses");
        Travel.Ship folder = new Travel.Ship(stats(ShipClass.WAYFARER, Upgrade.FOLD_DRIVE), Planets.EARTH_ORBIT, 6000, 100, false, -1, true);
        check(key(Travel.routeProblem(folder, Planets.HALCYON_ORBIT, Travel.Kind.DOCK, 100)).equals("nav.starhaven.needs_route"),
            "the Mk II is a star drive; only the route (no pilot here) is missing");
        // a charged drive refuses to start on an empty battery, and says what it needs
        ShipStats wf = stats(ShipClass.WAYFARER, Upgrade.FUSION_DRIVE, Upgrade.DEEP_SPACE_DRIVE);
        int cost = wf.fuelCost(Planets.EARTH_ORBIT, Planets.ASTEROID_BELT);
        Travel.Ship low = new Travel.Ship(wf, Planets.EARTH_ORBIT, 6000, 100, false, -1, true, null, 100);
        Travel.Ship full = new Travel.Ship(wf, Planets.EARTH_ORBIT, 6000, 100, false, -1, true, null, 60_000);
        check(key(Travel.routeProblem(low, Planets.ASTEROID_BELT, Travel.Kind.SURFACE, cost)).equals("propulsion.starhaven.needs_energy"), "empty battery refused");
        check(Travel.routeProblem(full, Planets.ASTEROID_BELT, Travel.Kind.SURFACE, cost) == null, "full battery: off it goes");
        h.succeed();
    }

    /** A Wayfarer on its Fusion Drive: exactly the stated fuel and the stated charge leave the ship at departure, nothing else. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void driveChargeLeavesTheBatteryConserved(GameTestHelper h) {
        var server = h.getLevel().getServer();
        SpaceData data = SpaceData.get(server);
        VesselRecord v = data.createVessel("Propulsion Test", ShipClass.WAYFARER);
        v.dimension = Planets.EARTH_ORBIT_KEY;
        v.ground = new Vec3(-31_000.5, 120, -31_000.5);
        v.state = VesselRecord.State.LANDED;
        v.upgrades.setItem(0, new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE));
        v.upgrades.setItem(1, new ItemStack(com.starhaven.registry.ModItems.UPGRADE_DEEP_SPACE_DRIVE));
        v.fuel = 6000;
        v.energy = 60_000;
        Planet to = Planets.ASTEROID_BELT;
        int fuel = Travel.fuelCost(v.stats(), v.planet(), to), charge = Propulsion.batteryEnergy(v.stats(), v.planet(), to);
        check(charge > 0, "a fusion journey between planets takes a charge");
        check(Vessels.launchProblem(server, v, Destination.surface(to)) == null, "can launch: " + Vessels.launchProblem(server, v, Destination.surface(to)));
        int fuel0 = v.fuel, energy0 = v.energy;
        Vessels.launch(server, v, Destination.surface(to));
        int burnt = fuel0 - v.fuel, drawn = energy0 - v.energy;
        // stop the test journey before any tick moves it
        v.state = VesselRecord.State.LANDED;
        v.destination = null;
        check(burnt == fuel, "fuel burnt " + burnt + " = stated " + fuel);
        check(drawn == charge, "energy drawn " + drawn + " = stated " + charge);
        // with the battery below the charge (+ life support for the crossing), the same launch is refused
        v.fuel = 6000;
        v.energy = charge - 1;
        check(key(Vessels.launchProblem(server, v, Destination.surface(to))).equals("propulsion.starhaven.needs_energy"), "not enough charge: refused");
        v.energy = 0;
        v.fuel = 0;
        h.succeed();
    }

    /** For every origin and every engine set, a farther destination never takes less time (distances as the navigation shows them). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void durationsGrowWithDistance(GameTestHelper h) {
        Upgrade[] engines = {Upgrade.ION_DRIVE, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUSION_DRIVE, Upgrade.FOLD_DRIVE};
        int checked = 0;
        for (int mask = 0; mask < 16; mask++) {
            Set<Upgrade> set = EnumSet.of(Upgrade.INTERSTELLAR_DRIVE);
            for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) set.add(engines[i]);
            ShipStats s = new ShipStats(ShipClass.ODYSSEY, set);
            for (Planet o : places()) {
                for (Planet a : places()) {
                    for (Planet b : places()) {
                        if (a.equals(o) || b.equals(o)) continue;
                        long ka = Planets.distanceKm(o, a), kb = Planets.distanceKm(o, b);
                        if (ka < kb) {
                            check(t(o, a, s) <= t(o, b, s), set + " from " + o.id() + ": " + a.id() + " (" + ka + " km, " + t(o, a, s) + " t) vs "
                                + b.id() + " (" + kb + " km, " + t(o, b, s) + " t)");
                            checked++;
                        }
                    }
                }
            }
        }
        com.starhaven.Starhaven.LOG.info("[propulsion-test] {} nearer/farther pairs checked", checked);
        h.succeed();
    }

    /** The documented balance table (STAGE6_PROPULSION.md), standard engines and each new engine. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void balanceTableNumbers(GameTestHelper h) {
        ShipStats std = stats(ShipClass.WAYFARER);
        check(t(Planets.EARTH, Planets.EARTH_ORBIT, std) == 400, "surface → orbit 20 s");
        check(t(Planets.EARTH_ORBIT, Planets.MOON, std) == 1200, "Earth → Moon 1 min");
        check(t(Planets.JUPITER_ORBIT, Planets.EUROPA, std) == 900 && t(Planets.SATURN_ORBIT, Planets.TITAN, std) == 900, "giant → moon 45 s");
        int mars = t(Planets.EARTH_ORBIT, Planets.MARS_ORBIT, std);
        check(Math.abs(mars - 3600) <= 20, "Earth → Mars 3 min: " + mars);
        int jupiter = t(Planets.EARTH_ORBIT, Planets.JUPITER_ORBIT, std), saturn = t(Planets.EARTH_ORBIT, Planets.SATURN_ORBIT, std);
        check(jupiter >= 8 * 1200 && jupiter <= 12 * 1200 && saturn >= 8 * 1200 && saturn <= 12 * 1200, "outer planets 8–12 min: " + jupiter + ", " + saturn);
        check(t(Planets.EARTH_ORBIT, Planets.HALCYON_ORBIT, std) == 24_000, "Halcyon 20 min");
        int elysian = t(Planets.EARTH_ORBIT, Planets.ELYSIAN_ORBIT, std);
        check(elysian > 24_000 && elysian < 36_000, "Elysian longer than Halcyon: " + elysian);
        check(t(Planets.EARTH_ORBIT, Planets.SATURN_ORBIT, stats(ShipClass.WAYFARER, Upgrade.FUSION_DRIVE)) < 5 * 1200, "fusion: Saturn under 5 min");
        check(t(Planets.EARTH_ORBIT, Planets.HALCYON_ORBIT, stats(ShipClass.WAYFARER, Upgrade.FOLD_DRIVE)) == 15_600, "Mk II: Halcyon 13 min");
        check(t(Planets.EARTH_ORBIT, Planets.HALCYON_ORBIT, stats(ShipClass.WAYFARER, Upgrade.INTERSTELLAR_DRIVE, Upgrade.ION_DRIVE)) == 19_200, "ion: Halcyon 16 min");
        // the Odyssey's bridge uses the very same times
        var server = h.getLevel().getServer();
        VesselRecord o = SpaceData.get(server).createVessel("Propulsion Odyssey", ShipClass.ODYSSEY);
        o.dimension = Planets.EARTH_ORBIT_KEY;
        o.upgrades.setItem(0, new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE));
        o.upgrades.setItem(1, new ItemStack(com.starhaven.registry.ModItems.UPGRADE_DEEP_SPACE_DRIVE));
        for (var r : com.starhaven.odyssey.Odysseys.routes(server, o, null)) {
            check(r.ticks() == Travel.ticks(Planets.EARTH_ORBIT, r.planet(), o.stats()), "Odyssey route " + r.planet().id() + " uses Travel.ticks");
            check(r.fuel() == Travel.fuelCost(o.stats(), Planets.EARTH_ORBIT, r.planet()), "Odyssey route fuel " + r.planet().id());
        }
        h.succeed();
    }

    private static String mmss(int ticks) {
        int s = Math.round(ticks / 20f);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    /** Writes the balance table (times per engine, fuel and charge per class) to the log for STAGE6_PROPULSION.md. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void logBalanceTable(GameTestHelper h) {
        Planet[][] legs = {{Planets.EARTH, Planets.EARTH_ORBIT}, {Planets.EARTH_ORBIT, Planets.LUNAR_ORBIT}, {Planets.JUPITER_ORBIT, Planets.EUROPA},
            {Planets.EARTH_ORBIT, Planets.VENUS}, {Planets.EARTH_ORBIT, Planets.MARS_ORBIT}, {Planets.EARTH_ORBIT, Planets.ASTEROID_BELT},
            {Planets.EARTH_ORBIT, Planets.JUPITER_ORBIT}, {Planets.EARTH_ORBIT, Planets.SATURN_ORBIT}, {Planets.MERCURY, Planets.SATURN_ORBIT},
            {Planets.HALCYON_ORBIT, Planets.VIRIDIA}, {Planets.EARTH_ORBIT, Planets.HALCYON_ORBIT}, {Planets.HALCYON_ORBIT, Planets.ELYSIAN_ORBIT},
            {Planets.EARTH_ORBIT, Planets.ELYSIAN_ORBIT}};
        Upgrade[][] sets = {{}, {Upgrade.EFFICIENT_ENGINE}, {Upgrade.DEEP_SPACE_DRIVE}, {Upgrade.ION_DRIVE, Upgrade.INTERSTELLAR_DRIVE},
            {Upgrade.FUSION_DRIVE}, {Upgrade.FUSION_DRIVE, Upgrade.ION_DRIVE}, {Upgrade.INTERSTELLAR_DRIVE}, {Upgrade.FOLD_DRIVE}};
        String[] names = {"chemical", "efficient", "deep", "ion", "fusion", "fusion+ion", "interstellar", "fold"};
        var log = com.starhaven.Starhaven.LOG;
        log.info("[propulsion-table] TIME | leg | {}", String.join(" | ", names));
        for (Planet[] l : legs) {
            StringBuilder b = new StringBuilder();
            for (Upgrade[] s : sets) b.append(" | ").append(mmss(t(l[0], l[1], stats(ShipClass.WAYFARER, s))));
            log.info("[propulsion-table] TIME | {} → {}{}", l[0].id(), l[1].id(), b);
        }
        for (ShipClass c : ShipClass.values()) {
            log.info("[propulsion-table] FUEL {} (capacity {}, battery {}) | leg | {}", c.id(), c.fuelCapacity, c.energyCapacity, String.join(" | ", names));
            for (Planet[] l : legs) {
                StringBuilder b = new StringBuilder();
                for (Upgrade[] s : sets) {
                    boolean fits = true;
                    for (Upgrade u : s) fits &= u.fits(c);
                    ShipStats st = stats(c, s);
                    int e = Propulsion.batteryEnergy(st, l[0], l[1]);
                    b.append(" | ").append(fits ? st.fuelCost(l[0], l[1]) + (e > 0 ? " +" + e + "E" : "") : "—");
                }
                log.info("[propulsion-table] FUEL {} | {} → {}{}", c.id(), l[0].id(), l[1].id(), b);
            }
        }
        h.succeed();
    }

    /** A three-stop plan: each leg's figures are the real ones, the totals are their sums, fuel carries over, the way back is priced. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void multiStopPlanSums(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        ShipStats s = stats(ShipClass.WAYFARER, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUSION_DRIVE, Upgrade.FUEL_POD);
        RoutePlan.Craft craft = new RoutePlan.Craft("Planner", s, Planets.EARTH_ORBIT, 9000, 90_000, 100, false, true, false);
        List<Planet> stops = List.of(Planets.MOON, Planets.ASTEROID_BELT, Planets.MARS);
        RoutePlan.Result r = RoutePlan.evaluate(player, craft, stops);
        check(r.legs().size() == 3, "three legs");
        int ticks = 0, fuel = 0, energy = 0, left = 9000;
        Planet at = Planets.EARTH_ORBIT;
        for (RoutePlan.Leg l : r.legs()) {
            check(l.from().equals(at), "legs chain: " + l.from().id());
            check(l.ticks() == Travel.ticks(l.from(), l.to(), s), "leg time is the real one");
            check(l.fuel() == Travel.fuelCost(s, l.from(), l.to()), "leg fuel is the real one");
            check(l.energy() == Propulsion.batteryEnergy(s, l.from(), l.to()), "leg charge is the real one");
            if (!l.refuelled()) check(l.fuelAfter() == Math.max(0, left - l.fuel()), "fuel carries over: " + l.fuelAfter());
            ticks += l.ticks();
            fuel += l.fuel();
            energy += l.energy();
            left = l.fuelAfter();
            at = l.to();
        }
        check(r.totalTicks() == ticks && r.totalFuel() == fuel && r.totalEnergy() == energy, "totals are the sums");
        check(r.back() != null && r.back().from().equals(Planets.MARS) && r.back().to().equals(Planets.EARTH_ORBIT)
            && r.back().fuel() == Travel.fuelCost(s, Planets.MARS, Planets.EARTH_ORBIT), "the way back from the last stop is priced");
        check(r.legs().get(2).problem() != null, "Mars' surface without a Heat Shield is flagged: " + r.legs().get(2).problem());
        check(!RoutePlan.dangers(Planets.MARS).isEmpty() && !RoutePlan.refuel(player, Planets.MOON).isEmpty(), "dangers and fuel sources listed");
        // at most five stops, unknown places dropped
        RoutePlan.set(player.getUUID(), List.of("moon", "mars", "nowhere", "venus", "titan", "europa", "earth", "mercury"));
        check(RoutePlan.stops(player.getUUID()).size() == RoutePlan.MAX_LEGS, "plans hold at most 5 stops");
        RoutePlan.set(player.getUUID(), List.of());
        check(RoutePlan.stops(player.getUUID()).isEmpty(), "cleared");
        h.succeed();
    }

    /** The engine page computes its examples with the real rules and says what does not fit. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void engineSheetShowsRealExamples(GameTestHelper h) {
        List<String> lines = new ArrayList<>();
        for (EngineSheet.Line l : EngineSheet.engine(ShipClass.WAYFARER, Set.of(), Propulsion.Engine.FUSION, 0)) lines.add(l.text().getString());
        String mars = Travel.duration(Travel.ticks(Planets.EARTH_ORBIT, Planets.MARS_ORBIT, stats(ShipClass.WAYFARER, Upgrade.FUSION_DRIVE))).getString();
        check(lines.stream().anyMatch(s -> s.contains(mars)), "a fusion example shows the real Mars time " + mars + ": " + lines);
        List<String> kestrel = new ArrayList<>();
        for (EngineSheet.Line l : EngineSheet.engine(ShipClass.KESTREL, Set.of(), Propulsion.Engine.FUSION, 0)) kestrel.add(l.text().getString());
        check(kestrel.getFirst().contains(Component.translatable("propulsion.starhaven.status.wrong_ship", ShipClass.KESTREL.displayName()).getString()),
            "a Kestrel is told fusion does not fit");
        check(EngineSheet.starReachEnergy(stats(ShipClass.WAYFARER, Upgrade.FOLD_DRIVE)) == 100.0, "Wayfarer Mk II: 100 ly per full battery");
        check(EngineSheet.solReach(stats(ShipClass.SKYLARK)).equals(Planets.MOON) || Planets.distanceKm(Planets.EARTH_ORBIT,
            EngineSheet.solReach(stats(ShipClass.SKYLARK))) < 1_000_000, "a Skylark's tanks stay near Earth");
        h.succeed();
    }
}

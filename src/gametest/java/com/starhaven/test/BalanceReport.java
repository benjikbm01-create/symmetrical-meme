package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.config.StarhavenConfig;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Stage 7A survival balance report (docs/BALANCE.md is written from it): the numbers the game actually uses, computed by
 * the game's own code, written to {@code build/gametest/balance-report.txt} (the run directory's parent). For every
 * spacecraft and journey: the smallest upgrade set the navigation computer demands ({@link Travel#routeProblem}, a pilot
 * who knows every route assumed), whether a Fuel Pod is then needed and fits, the fuel and the journey time at standard
 * engines; plus every Fabricator blueprint flattened into raw materials. Asserts only what balance must never break:
 * every place is connected to Earth both ways by a chain of journeys some spacecraft can fly.
 */
public final class BalanceReport implements FabricGameTest {

    /** Result of planning one journey for one class. */
    record Plan(ShipClass ship, Planet from, Planet to, Set<Upgrade> upgrades, int fuel, int capacity, int ticks, String problem) {
        boolean ok() {
            return problem == null;
        }
    }

    /** A problem's identity: its translation key and the keys of its component arguments (e.g. which module it asks for). */
    private static String key(Component c) {
        if (c == null) return null;
        if (!(c.getContents() instanceof TranslatableContents t)) return c.getString();
        StringBuilder b = new StringBuilder(t.getKey());
        for (Object a : t.getArgs()) {
            if (a instanceof Component ac && ac.getContents() instanceof TranslatableContents at) b.append('|').append(at.getKey());
        }
        return b.toString();
    }

    /** A pilot who knows every charted route (so interstellar legs are checked for everything else). */
    private static net.minecraft.server.level.ServerPlayer pilot;

    private static String problem(ShipClass ship, Set<Upgrade> ups, Planet from, Planet to) {
        ShipStats stats = new ShipStats(ship, ups);
        int cost = Travel.fuelCost(stats, from, to);
        if (cost < 0) return "no route";
        return key(Travel.routeProblem(new Travel.Ship(stats, from, Integer.MAX_VALUE, 100, false, -1, true, pilot, Integer.MAX_VALUE),
            to, Travel.Kind.SURFACE, cost));
    }

    /** The modules that change whether (or for how much fuel) a journey can be flown. */
    private static final List<Upgrade> ROUTE_MODULES = List.of(Upgrade.INTERSTELLAR_DRIVE, Upgrade.THERMAL_SHIELDING,
        Upgrade.DEEP_SPACE_DRIVE, Upgrade.RADIATION_SHIELDING, Upgrade.HEAT_SHIELD, Upgrade.PRESSURE_HULL, Upgrade.FUEL_POD,
        Upgrade.EFFICIENT_ENGINE);
    private static final Map<String, Plan> PLANS = new java.util.HashMap<>();

    /**
     * The smallest loadout of route modules (then the least fuel) with which the navigation computer allows the journey;
     * every subset up to the class's upgrade slots is tried. The Fuel Recycler (a late science-project reward) is left out.
     */
    static Plan plan(ShipClass ship, Planet from, Planet to) {
        return PLANS.computeIfAbsent(ship.id() + ">" + from.id() + ">" + to.id(), k -> search(ship, from, to));
    }

    private static Plan search(ShipClass ship, Planet from, Planet to) {
        if (ship.orbitOnly() && (!to.orbit() || !from.orbit())) return new Plan(ship, from, to, Set.of(), -1, 0, 0, "orbit only");
        List<Upgrade> fit = ROUTE_MODULES.stream().filter(u -> u.fits(ship)).toList();
        Plan best = null;
        String first = null;
        for (int mask = 0; mask < (1 << fit.size()); mask++) {
            if (Integer.bitCount(mask) > ship.upgradeSlots) continue;
            if (best != null && Integer.bitCount(mask) > best.upgrades().size()) continue;
            Set<Upgrade> ups = EnumSet.noneOf(Upgrade.class);
            for (int i = 0; i < fit.size(); i++) if ((mask & (1 << i)) != 0) ups.add(fit.get(i));
            String p = problem(ship, ups, from, to);
            if (mask == 0) first = p;
            if (p != null && !p.startsWith("nav.starhaven.needs_route")) continue;
            ShipStats stats = new ShipStats(ship, ups);
            Plan plan = new Plan(ship, from, to, ups, Travel.fuelCost(stats, from, to), stats.fuelCapacity(), Travel.ticks(from, to, stats), null);
            if (best == null || ups.size() < best.upgrades().size() || ups.size() == best.upgrades().size() && plan.fuel() < best.fuel()) best = plan;
        }
        if (best != null) return best;
        return new Plan(ship, from, to, Set.of(), -1, 0, 0, (first == null ? "?" : first.replace("nav.starhaven.", "")) + " (no loadout)");
    }

    private static String mmss(int ticks) {
        int s = Math.round(ticks / 20f);
        return s >= 60 ? (s / 60) + ":" + String.format("%02d", s % 60) : s + " s";
    }

    private static String ups(Set<Upgrade> u) {
        if (u.isEmpty()) return "-";
        StringBuilder b = new StringBuilder();
        for (Upgrade x : u) b.append(b.isEmpty() ? "" : "+").append(switch (x) {
            case FUEL_POD -> "Pod";
            case HEAT_SHIELD -> "Heat";
            case THERMAL_SHIELDING -> "Therm";
            case RADIATION_SHIELDING -> "Rad";
            case PRESSURE_HULL -> "Press";
            case DEEP_SPACE_DRIVE -> "DSD";
            case INTERSTELLAR_DRIVE -> "ISD";
            case EFFICIENT_ENGINE -> "Eff";
            default -> x.id();
        });
        return b.toString();
    }

    // ------------------------------------------------------------------ recipes flattened

    private static final Map<Item, FabricatorRecipe> MAKES = new LinkedHashMap<>();

    private static void flatten(Item item, double count, Map<String, Double> out, int depth) {
        FabricatorRecipe r = MAKES.get(item);
        if (r == null || depth > 8) {
            out.merge(BuiltInRegistries.ITEM.getKey(item).toString(), count, Double::sum);
            return;
        }
        for (FabricatorRecipe.Part p : r.parts()) {
            double n = count * p.count() / r.count();
            if (p.item() != null) flatten(p.item(), n, out, depth + 1);
            else out.merge("#" + p.tag().location(), n, Double::sum);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void balanceReport(GameTestHelper h) {
        pilot = h.makeMockServerPlayerInLevel();
        for (Planets.Star s : Planets.STARS) {
            if (!s.equals(Planets.SOL)) com.starhaven.discovery.Discoveries.unlock(pilot, Travel.routeResearch(s));
        }
        StringBuilder out = new StringBuilder();
        out.append("# Starhaven balance report (generated by BalanceReport GameTest; travel.time_percent=")
            .append(StarhavenConfig.TRAVEL_TIME_PERCENT.get()).append(")\n\n## Spacecraft\n");
        out.append(String.format(Locale.ROOT, "%-9s %7s %6s %5s %6s %8s %8s %5s%n", "class", "fuel", "cargo", "slots", "factor", "O2", "battery", "wear"));
        for (ShipClass c : ShipClass.values()) {
            ShipStats s = new ShipStats(c, Set.of());
            out.append(String.format(Locale.ROOT, "%-9s %7d %6d %5d %6.2f %8d %8d %5d%n", c.id(), c.fuelCapacity, c.cargoSlots,
                c.upgradeSlots, c.fuelFactor, s.oxygenCapacity(), c.energyCapacity, c.surfaceWear));
        }

        // Journeys: from the places people start from or stage through, to every place
        List<Planet> origins = new ArrayList<>(List.of(Planets.EARTH, Planets.EARTH_ORBIT, Planets.MOON, Planets.MARS, Planets.MARS_ORBIT,
            Planets.JUPITER_ORBIT, Planets.EUROPA, Planets.SATURN_ORBIT, Planets.TITAN, Planets.HALCYON_ORBIT, Planets.NERIDIA,
            Planets.ELYSIAN_ORBIT, Planets.NYX_ORBIT));
        Planets.ALL.stream().filter(p -> p.orbit() && p.system().equals("obsidian")).findFirst().ifPresent(origins::add);
        List<String> unreachable = new ArrayList<>();
        out.append("\n## Journeys: fuel / capacity (with the smallest upgrade set the route demands), time at standard engines\n");
        out.append("A problem names why no loadout of that class can fly it.\n");
        for (Planet from : origins) {
            out.append("\n### from ").append(from.id()).append('\n');
            out.append(String.format(Locale.ROOT, "%-16s", "to"));
            for (ShipClass c : ShipClass.values()) out.append(String.format(Locale.ROOT, " | %-30s", c.id()));
            out.append('\n');
            for (Planet to : Planets.ALL) {
                if (to.equals(from)) continue;
                out.append(String.format(Locale.ROOT, "%-16s", to.id()));
                boolean any = false;
                for (ShipClass c : ShipClass.values()) {
                    Plan p = plan(c, from, to);
                    String cell = p.ok() ? p.fuel() + "/" + p.capacity() + " " + mmss(p.ticks()) + " " + ups(p.upgrades())
                        : "X " + p.problem().replace("nav.starhaven.", "");
                    any |= p.ok();
                    out.append(String.format(Locale.ROOT, " | %-30s", cell.length() > 30 ? cell.substring(0, 30) : cell));
                }
                out.append('\n');
                if (!any && !com.starhaven.deepspace.DeepSpacePlaces.isDeepSpace(to)) unreachable.add(from.id() + " -> " + to.id());
            }
        }
        out.append("\nDirect legs no class can fly (staging through another place needed): ").append(unreachable).append('\n');

        // Every place must be reachable from Earth and Earth from every place, over legs some class can fly (staging allowed)
        List<String> stranded = new ArrayList<>();
        for (boolean outward : new boolean[] {true, false}) {
            java.util.Set<Planet> seen = new java.util.HashSet<>(List.of(Planets.EARTH));
            java.util.ArrayDeque<Planet> queue = new java.util.ArrayDeque<>(List.of(Planets.EARTH));
            while (!queue.isEmpty()) {
                Planet at = queue.poll();
                for (Planet next : Planets.ALL) {
                    if (seen.contains(next)) continue;
                    boolean flyable = false;
                    for (ShipClass c : ShipClass.values()) flyable |= (outward ? plan(c, at, next) : plan(c, next, at)).ok();
                    if (flyable) {
                        seen.add(next);
                        queue.add(next);
                    }
                }
            }
            for (Planet p : Planets.ALL) if (!seen.contains(p)) stranded.add((outward ? "cannot reach " : "cannot return from ") + p.id());
        }
        out.append("Places not connected to Earth (either way, staging allowed): ").append(stranded).append('\n');

        // Round trips home from each surface to Earth's surface in each class (how much a full expedition burns)
        out.append("\n## Single legs home to Earth orbit (what the way back costs)\n");
        for (Planet p : Planets.ALL) {
            out.append(String.format(Locale.ROOT, "%-16s", p.id()));
            for (ShipClass c : ShipClass.values()) {
                Plan back = plan(c, p, Planets.EARTH_ORBIT);
                out.append(String.format(Locale.ROOT, " | %-9s %-22s", c.id(), back.ok() ? back.fuel() + "/" + back.capacity() + " " + mmss(back.ticks())
                    : "X " + back.problem().replace("nav.starhaven.", "")));
            }
            out.append('\n');
        }

        // Fabricator blueprints flattened into raw materials
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            // only Starhaven parts are expanded (vanilla items are raw: "salvage_recycling" also makes iron ingots)
            if (BuiltInRegistries.ITEM.getKey(r.result()).getNamespace().equals("starhaven")) MAKES.putIfAbsent(r.result(), r);
        }
        out.append("\n## Fabricator blueprints, flattened through other blueprints into raw materials (per craft)\n");
        Map<String, String> rows = new TreeMap<>();
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            Map<String, Double> raw = new TreeMap<>();
            for (FabricatorRecipe.Part p : r.parts()) {
                if (p.item() != null) flatten(p.item(), p.count(), raw, 0);
                else raw.merge("#" + p.tag().location(), (double) p.count(), Double::sum);
            }
            double total = raw.values().stream().mapToDouble(Double::doubleValue).sum();
            StringBuilder b = new StringBuilder();
            raw.forEach((k, v) -> b.append(b.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, v % 1 == 0 ? "%.0f" : "%.1f", v)).append(' ')
                .append(k.replace("minecraft:", "").replace("starhaven:", "")));
            rows.put(String.format(Locale.ROOT, "%06.0f %s", 999999 - total, r.id()), String.format(Locale.ROOT, "%-34s x%d  %5.0f items  [%s]  %s",
                r.id(), r.count(), total, r.requiresDiscovery() == null ? "-" : r.requiresDiscovery(), b));
        }
        rows.values().forEach(v -> out.append(v).append('\n'));

        try {
            Path file = Path.of("..", "balance-report.txt");
            Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
            Starhaven.LOG.info("[balance] report written to {}", file.toAbsolutePath().normalize());
        } catch (IOException e) {
            throw new GameTestAssertException("cannot write the balance report: " + e);
        }
        if (!stranded.isEmpty()) throw new GameTestAssertException("places no chain of journeys connects to Earth: " + stranded);
        h.succeed();
    }
}

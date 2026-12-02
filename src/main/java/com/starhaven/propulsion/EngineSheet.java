package com.starhaven.propulsion;

import com.starhaven.propulsion.Propulsion.Engine;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Stage 6D: the engine page — for a ship class and its fitted modules, what each engine does: type, speed, fuel,
 * energy, range on full tanks, which ships take it, what it is best (and worst) at, and example journeys computed with
 * the real {@link Travel#ticks} and fuel rules. Built on the server (the time scale and fuel rules live there) as plain
 * lines; the Shipyard Console's "Engines" tab and the Odyssey's "Engines" page draw them.
 */
public final class EngineSheet {

    /** UiTheme colours (common code must not touch client classes). */
    public static final int TEXT = 0xFFE9F3F6, DIM = 0xFF92A9B8, CYAN = 0xFF7FE6F2, GO = 0xFF6BD66B, NO_GO = 0xFFF0624F, ORANGE = 0xFFF2922E,
        BLUE = 0xFF5BC8F5;

    public record Line(Component text, int colour) {}

    private EngineSheet() {}

    private static String n(long v) {
        return String.format("%,d", v);
    }

    /** Example journeys: two inside the solar system's neighbourhood, two between planets, two between stars. */
    private static List<Planet[]> examples(ShipClass c, Engine e) {
        List<Planet[]> out = new ArrayList<>();
        if (!c.orbitOnly()) out.add(new Planet[]{Planets.EARTH, Planets.EARTH_ORBIT});
        out.add(new Planet[]{Planets.EARTH_ORBIT, Planets.LUNAR_ORBIT});
        out.add(new Planet[]{Planets.EARTH_ORBIT, Planets.MARS_ORBIT});
        out.add(new Planet[]{Planets.EARTH_ORBIT, Planets.SATURN_ORBIT});
        if (c.interstellarCapable() && (e == null || e == Engine.ION || e == Engine.INTERSTELLAR || e == Engine.FOLD)) {
            out.add(new Planet[]{Planets.EARTH_ORBIT, Planets.HALCYON_ORBIT});
            out.add(new Planet[]{Planets.EARTH_ORBIT, Planets.ELYSIAN_ORBIT});
        }
        return out;
    }

    /** The stats an engine is shown with on its own (the Ion Drive's star crossing assumes an Interstellar Drive beside it). */
    static ShipStats alone(ShipClass c, Engine e) {
        Set<Upgrade> set = EnumSet.noneOf(Upgrade.class);
        if (e.upgrade != null) set.add(e.upgrade);
        if (e == Engine.ION && c.interstellarCapable()) set.add(Upgrade.INTERSTELLAR_DRIVE);
        return new ShipStats(c, set);
    }

    /** "Earth Orbit → Mars Orbit: 1 m 29 s (−51 %) · 4,720 fuel · 4,880 E" with these stats. */
    public static Component example(ShipStats s, Planet from, Planet to) {
        int t = Travel.ticks(from, to, s), std = Travel.ticks(from, to, new ShipStats(s.ship(), Set.of()));
        int fuel = Travel.fuelCost(s, from, to), e = Propulsion.batteryEnergy(s, from, to);
        Component pct = t == std ? Component.empty() : Component.literal(String.format(" (%+d %%)", Math.round(100.0 * (t - std) / std)));
        Component energy = e > 0 ? Component.translatable("propulsion.starhaven.example_energy", n(e)) : Component.empty();
        return Component.translatable("propulsion.starhaven.example", from.displayName(), to.displayName(), Travel.duration(t), pct, n(fuel), energy);
    }

    /** Farthest place of the Sun's system (by distance) a full tank reaches from Earth orbit, other requirements aside. */
    public static Planet solReach(ShipStats s) {
        Planet best = Planets.EARTH_ORBIT;
        long bestKm = -1;
        for (Planet p : Planets.ALL) {
            if (!Planets.star(p).equals(Planets.SOL) || p.equals(Planets.EARTH_ORBIT) || s.ship().orbitOnly() && !p.orbit()) continue;
            int cost = Travel.fuelCost(s, Planets.EARTH_ORBIT, p);
            long km = Planets.distanceKm(Planets.EARTH_ORBIT, p);
            if (cost >= 0 && cost <= s.fuelCapacity() && km > bestKm) {
                bestKm = km;
                best = p;
            }
        }
        return best;
    }

    /** Light years one full tank crosses between orbits of two stars (0 without a star drive). */
    public static double starReachFuel(ShipStats s) {
        if (!Propulsion.hasStarDrive(s)) return 0;
        double factor = s.fuelFactor() * (s.has(Upgrade.FOLD_DRIVE) ? Propulsion.FOLD_FUEL : Propulsion.INTERSTELLAR_FUEL);
        double r = s.fuelCapacity() / (Planets.INTERSTELLAR_FUEL * factor);
        return Planets.HALCYON_LY * r * r;
    }

    /** Light years a full battery's fold charge covers (Fold Drive Mk II), or -1 when no charge limits it. */
    public static double starReachEnergy(ShipStats s) {
        if (!s.has(Upgrade.FOLD_DRIVE) || s.energyCapacity() <= 0) return -1;
        return s.energyCapacity() / (double) Propulsion.foldEnergyPerLy(s.ship());
    }

    private static String classes(Engine e) {
        StringBuilder b = new StringBuilder();
        for (ShipClass c : ShipClass.values()) {
            if (!e.fits(c)) continue;
            if (!b.isEmpty()) b.append(", ");
            b.append(c.displayName().getString());
        }
        return b.toString();
    }

    /** The energy line for an engine on this class (with the class's real numbers). */
    private static Component energy(ShipClass c, Engine e) {
        return switch (e) {
            case FUSION -> Component.translatable(c.energyCapacity > 0 ? "propulsion.starhaven.energy.fusion" : "propulsion.starhaven.energy.fusion_fuel",
                n(Propulsion.fusionPower(c)), n(Propulsion.ENERGY_PER_FUEL));
            case FOLD -> Component.translatable("propulsion.starhaven.energy.fold", n(Propulsion.foldEnergyPerLy(c)),
                n(Math.round(Propulsion.foldEnergyPerLy(c) * Planets.HALCYON_LY)));
            default -> Component.translatable("propulsion.starhaven.energy.none");
        };
    }

    /**
     * Every line about one engine for a ship of class {@code c} that has {@code fitted} installed; {@code carried} is how
     * many of the module the viewer carries (-1: not shown).
     */
    public static List<Line> engine(ShipClass c, Set<Upgrade> fitted, Engine e, int carried) {
        List<Line> out = new ArrayList<>();
        boolean fits = e.fits(c), installed = e.upgrade == null || fitted.contains(e.upgrade);
        Component status = !fits ? Component.translatable("propulsion.starhaven.status.wrong_ship", c.displayName())
            : installed ? Component.translatable(e.upgrade == null ? "propulsion.starhaven.status.always" : "propulsion.starhaven.status.installed")
            : carried > 0 ? Component.translatable("propulsion.starhaven.status.carried", carried)
            : Component.translatable("propulsion.starhaven.status.missing");
        out.add(new Line(Component.translatable("propulsion.starhaven.title", e.displayName(), status), !fits ? ORANGE : installed ? GO : CYAN));
        out.add(new Line(Component.translatable("propulsion.starhaven.type." + e.id()), TEXT));
        out.add(new Line(Component.translatable("propulsion.starhaven.speed." + e.id()), TEXT));
        out.add(new Line(Component.translatable("propulsion.starhaven.fuel." + e.id()), TEXT));
        out.add(new Line(energy(c, e), e == Engine.FUSION || e == Engine.FOLD ? BLUE : DIM));
        ShipStats s = alone(c, e);
        out.add(new Line(Component.translatable("propulsion.starhaven.range", n(s.fuelCapacity()), solReach(s).displayName()), TEXT));
        if (c.interstellarCapable() && Propulsion.hasStarDrive(s)) {
            out.add(new Line(Component.translatable("propulsion.starhaven.range_stars", String.format("%.0f", starReachFuel(s))), TEXT));
            double le = starReachEnergy(s);
            if (le >= 0) out.add(new Line(Component.translatable("propulsion.starhaven.range_energy", n(s.energyCapacity()), String.format("%.0f", le)), BLUE));
        }
        out.add(new Line(Component.translatable("propulsion.starhaven.fits", classes(e)), fits ? DIM : ORANGE));
        out.add(new Line(Component.translatable("propulsion.starhaven.best." + e.id()), GO));
        out.add(new Line(Component.translatable("propulsion.starhaven.weak." + e.id()), ORANGE));
        out.add(new Line(Component.translatable("propulsion.starhaven.examples", c.displayName()), CYAN));
        for (Planet[] leg : examples(c, e)) out.add(new Line(Component.literal("  ").append(example(s, leg[0], leg[1])), TEXT));
        return out;
    }

    /** The ship as fitted: which engine drives each kind of journey, with its real examples. */
    public static List<Line> fitted(ShipStats s) {
        List<Line> out = new ArrayList<>();
        MutableComponent names = Component.empty();
        for (Engine e : Engine.values()) {
            if (e.upgrade == null || !s.has(e.upgrade)) continue;
            if (!names.getString().isEmpty()) names.append(", ");
            names.append(e.displayName());
        }
        out.add(new Line(names.getString().isEmpty() ? Component.translatable("propulsion.starhaven.fitted_none")
            : Component.translatable("propulsion.starhaven.fitted", names), CYAN));
        out.add(new Line(Component.translatable("propulsion.starhaven.fitted_drives",
            Propulsion.cruiseEngine(s, Propulsion.Leg.LOCAL).displayName(),
            Propulsion.cruiseEngine(s, Propulsion.Leg.INTERPLANETARY).displayName(),
            s.ship().interstellarCapable() && Propulsion.hasStarDrive(s) ? Propulsion.cruiseEngine(s, Propulsion.Leg.INTERSTELLAR).displayName()
                : Component.translatable("propulsion.starhaven.no_star_drive")), DIM));
        for (Planet[] leg : examples(s.ship(), null)) {
            if (Planets.interstellar(leg[0], leg[1]) && !Propulsion.hasStarDrive(s)) continue;
            out.add(new Line(Component.literal("  ").append(example(s, leg[0], leg[1])), TEXT));
        }
        return out;
    }

    // ------------------------------------------------------------------ to NBT (for the screens)

    private static ListTag tag(ServerPlayer player, List<Line> lines) {
        ListTag out = new ListTag();
        for (Line l : lines) {
            CompoundTag t = new CompoundTag();
            t.putString("t", Component.Serializer.toJson(l.text(), player.registryAccess()));
            t.putInt("c", l.colour());
            out.add(t);
        }
        return out;
    }

    /** {fitted: [lines], engines: [{id, installed, fits, have, lines}]} for one ship. */
    public static CompoundTag sheet(ServerPlayer player, ShipStats s) {
        CompoundTag t = new CompoundTag();
        t.put("fitted", tag(player, fitted(s)));
        ListTag engines = new ListTag();
        for (Engine e : Engine.values()) {
            CompoundTag x = new CompoundTag();
            x.putString("id", e.id());
            x.putBoolean("installed", e.upgrade == null || s.has(e.upgrade));
            x.putBoolean("fits", e.fits(s.ship()));
            int have = e.upgrade == null ? -1 : player.getInventory().countItem(e.upgrade.item());
            x.putInt("have", have);
            x.putString("item", e.upgrade == null ? "" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.upgrade.item()).toString());
            x.putString("name", Component.Serializer.toJson(e.displayName(), player.registryAccess()));
            x.put("lines", tag(player, engine(s.ship(), s.upgrades(), e, have)));
            engines.add(x);
        }
        t.put("engines", engines);
        return t;
    }
}

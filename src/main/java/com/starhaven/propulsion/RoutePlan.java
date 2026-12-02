package com.starhaven.propulsion;

import com.starhaven.galaxy.Galaxy;
import com.starhaven.propulsion.Propulsion.Engine;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Dock;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stage 6D: multi-stop route plans (brief §57). A pilot queues up to {@link #MAX_LEGS} destinations on the galaxy map;
 * the plan shows each leg's time, fuel and drive charge with the ship's real engines, where fuel can be had at each
 * stop, the dangers there, and what the way back from the last stop costs. The plan is <b>advisory</b>: nothing
 * travels by itself, every leg is launched by the pilot from Navigation (or the Odyssey's bridge). Plans are a screen
 * selection, kept per player while the server runs (not saved).
 */
public final class RoutePlan {

    public static final int MAX_LEGS = 5;

    private static final Map<UUID, List<String>> PLANS = new HashMap<>();

    /** Places where fuel can be made, as far as anyone knows (machines that need a raw material found there). */
    private static final Map<String, String> FUEL_SOURCES = Map.of(
        "earth", "propulsion.starhaven.source.earth",
        "moon", "propulsion.starhaven.source.moon",
        "titan", "propulsion.starhaven.source.titan",
        "neridia", "propulsion.starhaven.source.neridia");

    private RoutePlan() {}

    public static List<Planet> stops(UUID player) {
        List<Planet> out = new ArrayList<>();
        for (String id : PLANS.getOrDefault(player, List.of())) Planets.byId(id).ifPresent(out::add);
        return out;
    }

    /** Replaces a player's plan (unknown places dropped, at most {@link #MAX_LEGS}). */
    public static void set(UUID player, List<String> ids) {
        List<String> clean = new ArrayList<>();
        for (String id : ids) if (clean.size() < MAX_LEGS && Planets.byId(id).isPresent()) clean.add(id);
        if (clean.isEmpty()) PLANS.remove(player);
        else PLANS.put(player, clean);
    }

    // ------------------------------------------------------------------ the ship a plan is for

    /** What a plan needs to know about the ship (its stats, where it is, its reserves, its pilot's knowledge). */
    public record Craft(String name, ShipStats stats, Planet here, int fuel, int energy, int condition, boolean kit, boolean deepSpace,
                        boolean odyssey) {}

    /**
     * The ship named by a screen reference: {@code ship} = a shuttle the player sits in (or stands beside), {@code vessel}
     * = the vessel the player is aboard. Null when the player has no business planning for it.
     */
    @Nullable
    public static Craft craft(ServerPlayer player, CompoundTag ref) {
        if (ref.contains("ship")) {
            Entity e = player.level().getEntity(ref.getInt("ship"));
            if (e instanceof SkylarkEntity s && (s.hasPassenger(player) || player.distanceToSqr(s) < 32 * 32)) {
                Travel.Ship t = s.travelInfo();
                return new Craft(s.getDisplayName().getString(), t.stats(), t.here(), t.fuel(), Integer.MAX_VALUE, t.condition(), t.hasStationKit(),
                    t.deepSpace(), false);
            }
            return null;
        }
        if (ref.contains("vessel")) {
            VesselRecord v = SpaceData.get(player.server).vessel(ref.getInt("vessel"));
            if (v == null || Vessels.of(player) != v) return null;
            return craft(v);
        }
        return null;
    }

    public static Craft craft(VesselRecord v) {
        return new Craft(v.name, v.stats(), v.planet(), v.fuel, v.energy, v.condition, false, true, com.starhaven.odyssey.Odysseys.is(v));
    }

    // ------------------------------------------------------------------ evaluation

    /** One leg as the plan sees it. {@code problem}: cannot be flown as planned; {@code warning}: can, with care. */
    public record Leg(Planet from, Planet to, int ticks, int fuel, int energy, Engine engine, int fuelAfter, int energyAfter, boolean refuelled,
                      @Nullable Component problem, @Nullable Component warning, List<Component> refuel, List<Component> dangers) {}

    /** The whole plan: its legs, the way back to where it starts, and the totals of the legs. */
    public record Result(Craft craft, List<Leg> legs, @Nullable Leg back, int totalTicks, int totalFuel, int totalEnergy) {}

    public static Result evaluate(ServerPlayer player, Craft c, List<Planet> stops) {
        List<Leg> legs = new ArrayList<>();
        int fuel = c.fuel(), energy = c.energy(), ticks = 0, burnt = 0, charged = 0;
        Planet at = c.here();
        for (Planet raw : stops) {
            Planet to = c.odyssey() && !raw.orbit() ? Planets.orbitOf(raw) : raw;   // the flagship parks in orbit
            Leg l = leg(player, c, at, to, fuel, energy, true);
            legs.add(l);
            ticks += l.ticks();
            burnt += l.fuel();
            charged += l.energy();
            fuel = l.fuelAfter();
            energy = l.energyAfter();
            at = to;
        }
        Leg back = legs.isEmpty() || at.equals(c.here()) ? null : leg(player, c, at, c.here(), fuel, energy, true);
        return new Result(c, legs, back, ticks, burnt, charged);
    }

    private static Leg leg(ServerPlayer player, Craft c, Planet from, Planet to, int fuel, int energy, boolean pads) {
        ShipStats s = c.stats();
        int cost = Travel.fuelCost(s, from, to), ticks = Travel.ticks(from, to, s), charge = Propulsion.batteryEnergy(s, from, to);
        Engine engine = Propulsion.cruiseEngine(s, Propulsion.leg(from, to));
        List<Component> refuel = refuel(player, to), dangers = dangers(to);
        Component problem = null, warning = null;
        boolean refuelled = false;
        if (from.equals(to)) problem = Component.translatable("propulsion.starhaven.plan.same_place");
        if (problem == null && cost > s.fuelCapacity()) {
            problem = Travel.routeProblem(new Travel.Ship(s, from, cost, c.condition(), c.kit(), -1, c.deepSpace(), player, energy), to,
                to.orbit() ? Travel.Kind.DOCK : Travel.Kind.SURFACE, cost);
        }
        if (problem == null && fuel < cost) {
            // short of fuel: fine if the previous stop sells or makes it (the plan then assumes full tanks from there)
            if (!refuel(player, from).isEmpty()) {
                warning = Component.translatable("propulsion.starhaven.plan.refuel_first", String.format("%,d", cost - fuel), from.displayName());
                fuel = s.fuelCapacity();
                refuelled = true;
            } else {
                problem = Component.translatable("propulsion.starhaven.plan.short_fuel", String.format("%,d", cost - fuel));
            }
        }
        if (problem == null) {
            problem = Travel.routeProblem(new Travel.Ship(s, from, fuel, c.condition(), c.kit(), -1, c.deepSpace(), player, energy), to,
                to.orbit() ? Travel.Kind.DOCK : Travel.Kind.SURFACE, cost);
        }
        if (problem == null && c.odyssey() && !to.orbit()) problem = Component.translatable("propulsion.starhaven.plan.odyssey_orbit");
        if (problem == null && pads && to.orbit() && !c.odyssey() && !c.kit() && !arrivalPad(player, to)) {
            problem = Component.translatable(s.ship().shuttle() ? "nav.starhaven.needs_kit" : "nav.starhaven.found_with_shuttle");
        }
        return new Leg(from, to, ticks, cost, charge, engine, Math.max(0, fuel - cost), Math.max(0, energy - charge), refuelled, problem, warning,
            refuel, dangers);
    }

    /** A pad to arrive at in an orbit (shuttles and the Wayfarer need one; the Odyssey parks anywhere). */
    private static boolean arrivalPad(ServerPlayer player, Planet orbit) {
        for (Dock d : SpaceData.get(player.server).docks()) {
            if (d.vessel < 0 && d.dimension.equals(orbit.dimension()) && d.allows(player)) return true;
        }
        return false;
    }

    /** Where fuel can be had at a place: pads with fuel in their tanks (as last seen), and places that make it. */
    public static List<Component> refuel(ServerPlayer player, Planet p) {
        List<Component> out = new ArrayList<>();
        SpaceData data = SpaceData.get(player.server);
        for (Dock d : data.docks()) {
            if (d.vessel >= 0 || !d.dimension.equals(p.dimension()) || d.fuelSeen <= 0 || !d.allows(player)) continue;
            var st = d.station >= 0 ? data.station(d.station) : null;
            out.add(Component.translatable("propulsion.starhaven.plan.pad_fuel", st == null ? d.name : st.name + " — " + d.name,
                String.format("%,d", d.fuelSeen)));
        }
        out.addAll(com.starhaven.infra.Hubs.refuel(player, p));   // Stage 6I: transportation hubs (fuel as last seen)
        String source = FUEL_SOURCES.get(p.id());
        if (source != null) out.add(Component.translatable(source));
        return out;
    }

    /** What a place does to visitors, for the plan's danger line. */
    public static List<Component> dangers(Planet p) {
        List<Component> out = new ArrayList<>();
        for (Planet.Hazard h : p.hazards()) out.add(Component.translatable("propulsion.starhaven.hazard." + h.name().toLowerCase()));
        if (p.body().equals("mars") && !p.orbit()) out.add(Component.translatable("propulsion.starhaven.hazard.dust_storms"));
        if (!p.orbit() && !p.breathable()) out.add(Component.translatable("propulsion.starhaven.hazard.no_air"));
        if (p.orbit()) out.add(Component.translatable("propulsion.starhaven.hazard.vacuum"));
        return out;
    }

    // ------------------------------------------------------------------ to NBT (the galaxy map, the bridge)

    private static String json(ServerPlayer player, Component c) {
        return Component.Serializer.toJson(c, player.registryAccess());
    }

    private static CompoundTag legTag(ServerPlayer player, Leg l) {
        CompoundTag t = new CompoundTag();
        t.putString("from", l.from().id());
        t.putString("to", l.to().id());
        t.putInt("ticks", l.ticks());
        t.putInt("fuel", l.fuel());
        t.putInt("energy", l.energy());
        t.putString("engine", json(player, l.engine().displayName()));
        t.putInt("fuelAfter", l.fuelAfter());
        t.putBoolean("refuelled", l.refuelled());
        if (l.problem() != null) t.putString("problem", json(player, l.problem()));
        if (l.warning() != null) t.putString("warning", json(player, l.warning()));
        ListTag refuel = new ListTag(), dangers = new ListTag();
        for (Component c : l.refuel()) refuel.add(StringTag.valueOf(json(player, c)));
        for (Component c : l.dangers()) dangers.add(StringTag.valueOf(json(player, c)));
        t.put("refuel", refuel);
        t.put("dangers", dangers);
        return t;
    }

    /** One destination's figures from where the ship is (for the map's route lines and the place list). */
    private static CompoundTag reachTag(ServerPlayer player, Craft c, Planet to, boolean pads) {
        Leg l = leg(player, c, c.here(), to, c.fuel(), c.energy(), pads);
        CompoundTag t = new CompoundTag();
        t.putString("id", to.id());
        t.putInt("ticks", l.ticks());
        t.putInt("fuel", l.fuel());
        t.putInt("energy", l.energy());
        if (l.problem() != null) t.putString("problem", json(player, l.problem()));
        return t;
    }

    /**
     * Everything the galaxy map's planning mode shows: the ship, its reach to every charted star and place, and the
     * player's plan evaluated leg by leg.
     */
    public static CompoundTag info(ServerPlayer player, Craft c) {
        CompoundTag t = new CompoundTag();
        ShipStats s = c.stats();
        t.putBoolean("ok", true);
        t.putString("name", c.name());
        t.putString("class", s.ship().id());
        t.putString("here", c.here().id());
        t.putInt("fuel", c.fuel());
        t.putInt("capacity", s.fuelCapacity());
        t.putInt("energy", c.energy() == Integer.MAX_VALUE ? -1 : c.energy());
        t.putInt("energyCapacity", s.energyCapacity());
        t.putBoolean("odyssey", c.odyssey());
        StringBuilder names = new StringBuilder();
        for (Engine e : Engine.values()) {
            if (e.upgrade == null || !s.has(e.upgrade)) continue;
            if (!names.isEmpty()) names.append(", ");
            names.append(e.displayName().getString());
        }
        t.putString("engines", names.toString());
        ListTag stars = new ListTag();
        for (Planets.Star star : Planets.STARS) {
            if (star.equals(Planets.star(c.here())) || !Galaxy.charted(player, star)) continue;
            Planet orbit = Planets.aroundStar(star).stream().filter(Planet::orbit).findFirst().orElse(null);
            if (orbit == null) continue;
            CompoundTag x = reachTag(player, c, orbit, false);   // the crossing itself (a pad is the place's concern)
            x.putString("star", star.id());
            stars.add(x);
        }
        t.put("stars", stars);
        ListTag places = new ListTag();
        for (Planet p : Planets.ALL) {
            if (p.equals(c.here()) || !Galaxy.charted(player, Planets.star(p))) continue;
            places.add(reachTag(player, c, p, true));
        }
        t.put("places", places);
        Result r = evaluate(player, c, stops(player.getUUID()));
        ListTag legs = new ListTag(), ids = new ListTag();
        for (Leg l : r.legs()) {
            legs.add(legTag(player, l));
            ids.add(StringTag.valueOf(l.to().id()));
        }
        t.put("legs", legs);
        t.put("stops", ids);
        if (r.back() != null) t.put("back", legTag(player, r.back()));
        t.putInt("totalTicks", r.totalTicks());
        t.putInt("totalFuel", r.totalFuel());
        t.putInt("totalEnergy", r.totalEnergy());
        return t;
    }
}

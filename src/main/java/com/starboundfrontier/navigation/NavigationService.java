package com.starboundfrontier.navigation;

import com.starboundfrontier.dock.DockRegistry;
import com.starboundfrontier.interior.Interiors;
import com.starboundfrontier.ship.ShipExterior;
import com.starboundfrontier.ship.ShipTravel;
import com.starboundfrontier.ship.SpacecraftEntity;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.Destination;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FlightPlan;
import com.starboundfrontier.travel.FuelDepotRegistry;
import com.starboundfrontier.travel.FuelGrade;
import com.starboundfrontier.travel.TravelCalculator;
import com.starboundfrontier.travel.TravelEstimate;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.handlers.SpaceStationHandler;
import earth.terrarium.adastra.common.handlers.base.SpaceStation;
import earth.terrarium.adastra.common.planets.AdAstraData;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Builds navigation-computer data and validates courses for both kinds of spacecraft. Server side only; computed on
 * request (a few dozen cheap estimates), never per tick.
 */
public final class NavigationService {

    public static final double MAX_USE_DISTANCE_SQR = 8 * 8;
    /** Base avionics energy every crewed launch needs, on top of components' launch energy. */
    public static final long CREWED_LAUNCH_ENERGY = 500;
    /** Warn when a component drops below this condition (thousandths). */
    public static final int CONDITION_WARNING = 250;

    private NavigationService() {}

    public static ShipContext contextFor(SpacecraftRecord record) {
        return new RecordContext(record);
    }

    public static ShipContext contextFor(Rocket rocket) {
        return new RocketContext(rocket);
    }

    /** Resolves a packet key to a ship the player may operate right now. */
    /** A non-spectator player standing inside this ship's interior. */
    public static boolean aboard(ServerPlayer player, SpacecraftRecord record) {
        return !player.isSpectator() && Interiors.isInterior(player.level())
            && record.equals(Interiors.recordAt(player.server, player.blockPosition()));
    }

    public static Optional<ShipContext> resolve(ServerPlayer player, String key) {
        if (player.isSpectator()) return Optional.empty();
        if (key.startsWith("rocket:")) {
            try {
                Entity e = player.level().getEntity(Integer.parseInt(key.substring(7)));
                if (e instanceof Rocket rocket && canUse(player, rocket)) return Optional.of(contextFor(rocket));
            } catch (NumberFormatException ignored) {
            }
            return Optional.empty();
        }
        if (key.startsWith("ship:")) {
            try {
                SpacecraftRecord record = SpacecraftRegistry.get(player.server).get(UUID.fromString(key.substring(5)));
                if (record != null && canUse(player, record)) return Optional.of(contextFor(record));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Optional.empty();
    }

    public static boolean canUse(ServerPlayer player, Rocket rocket) {
        if (!rocket.isAlive() || rocket.isLaunching() || rocket.hasLaunched()) return false;
        if (player.level() != rocket.level()) return false;
        return player.getVehicle() == rocket || player.distanceToSqr(rocket) <= MAX_USE_DISTANCE_SQR;
    }

    /** Crewed ships are flown from their own cockpit (or checked from beside the hull). */
    public static boolean canUse(ServerPlayer player, SpacecraftRecord record) {
        if (Interiors.isInterior(player.level())) return record.equals(Interiors.recordAt(player.server, player.blockPosition()));
        SpacecraftEntity exterior = ShipExterior.find(player.server, record);
        return exterior != null && exterior.level() == player.level() && player.distanceToSqr(exterior) <= MAX_USE_DISTANCE_SQR;
    }

    // ------------------------------------------------------------------ building

    private record Candidate(Destination dest, CelestialBody body, Planet planet, String label,
                             TravelEstimate est, TravelEstimate back, Destination.Type calcType) {}

    public static NavigationData build(ServerPlayer player, Rocket rocket) {
        return build(player, contextFor(rocket));
    }

    public static NavigationData build(ServerPlayer player, ShipContext ctx) {
        MinecraftServer server = player.server;
        HolderLookup.Provider registries = server.registryAccess();
        SpacecraftStats stats = ctx.stats();
        long fuelMb = ctx.fuelMb();
        FluidResource fuel = ctx.fuel();
        double density = fuel.isBlank() && stats.requiredFuel() != null ? FuelGrade.CRYOGENIC : FuelGrade.density(fuel);

        Optional<CelestialBodies.Site> originSite = CelestialBodies.INSTANCE.siteOf(ctx.dimension());
        CelestialBody origin = originSite.map(s -> CelestialBodies.INSTANCE.get(s.body())).orElse(null);
        boolean originOrbit = originSite.map(CelestialBodies.Site::orbit).orElse(false);
        Planet originPlanet = AdAstraData.getPlanet(ctx.dimension());
        double originGravity = originOrbit || originPlanet == null ? 0 : originPlanet.gravity();

        Set<String> disabled = Arrays.stream(AdAstraConfig.disabledPlanets.split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        FuelDepotRegistry depots = FuelDepotRegistry.get(server);
        DockRegistry docks = DockRegistry.get(server);
        UUID shipId = ctx instanceof RecordContext rc ? rc.record().id() : null;
        // A crewed ship may only target its owner's clamps, whoever is reading the console.
        UUID dockOwner = ctx instanceof RecordContext rc2 ? rc2.record().owner() : player.getUUID();

        // 1. Candidate destinations and their estimates.
        List<Candidate> candidates = new ArrayList<>();
        if (origin != null) {
            for (CelestialBody body : CelestialBodies.INSTANCE.all()) {
                Planet planet = AdAstraData.getPlanet(key(body.dimension()));
                if (planet == null) continue;
                List<Destination> dests = new ArrayList<>();
                List<String> labels = new ArrayList<>();
                boolean sameSurface = !originOrbit && body.dimension().equals(origin.dimension());
                if (!sameSurface) {
                    dests.add(Destination.surface(body.dimension()));
                    labels.add("");
                }
                if (!ctx.crewed()) {
                    planet.orbit().ifPresent(orbitKey -> {
                        dests.add(Destination.orbit(body.dimension()));
                        labels.add("");
                        ServerLevel orbitLevel = server.getLevel(orbitKey);
                        if (orbitLevel != null) {
                            for (SpaceStation station : SpaceStationHandler.getOwnedSpaceStations(player, orbitLevel)) {
                                dests.add(Destination.station(body.dimension(), station.position()));
                                labels.add(station.name().getString());
                            }
                        }
                    });
                } else {
                    List<ResourceKey<Level>> dims = new ArrayList<>(List.of(planet.dimension()));
                    planet.orbit().ifPresent(dims::add);
                    for (ResourceKey<Level> dim : dims) {
                        for (DockRegistry.Dock dock : docks.in(dim, dockOwner)) {
                            if (shipId != null && shipId.equals(dock.occupant()) && dim.equals(ctx.dimension())) continue;
                            dests.add(Destination.dock(body.dimension(), dock.pos()));
                            labels.add(dock.name());
                        }
                    }
                }
                for (int i = 0; i < dests.size(); i++) {
                    Destination dest = dests.get(i);
                    Destination.Type calcType = dest.isOrbital() ? Destination.Type.ORBIT : Destination.Type.SURFACE;
                    TravelEstimate est = TravelCalculator.estimate(origin, originOrbit, body, calcType, stats, density);
                    TravelEstimate back = TravelCalculator.estimate(body, dest.isOrbital(), origin,
                        originOrbit ? Destination.Type.ORBIT : Destination.Type.SURFACE, stats, density);
                    candidates.add(new Candidate(dest, body, planet, labels.get(i), est, back, calcType));
                }
            }
        }

        // 2. Compatibility, warnings, routes.
        List<Component> shipWarnings = shipWarnings(ctx, stats);
        List<NavigationData.Entry> entries = new ArrayList<>();
        for (Candidate c : candidates) {
            List<Component> blockers = blockers(ctx, stats, c, originGravity, origin, disabled, docks, shipId);
            List<Component> warnings = new ArrayList<>();
            ResourceKey<Level> destDim = destinationDimension(c);
            FuelDepotRegistry.Supply supply = depots.supplyIn(destDim);
            if (c.dest().type() == Destination.Type.DOCK && supply.depots() == 0) {
                warnings.add(Component.translatable("nav.starbound_frontier.warn.unverified_fuel"));
            }
            Component route = null;
            if (blockers.isEmpty() && c.est().fuel() > fuelMb) route = route(c, candidates, ctx, stats, density, depots, fuelMb, disabled, docks, shipId, originGravity, origin);
            Planet envPlanet = Optional.ofNullable(AdAstraData.getPlanet(destDim)).orElse(c.planet());
            int duration = ctx.crewed() ? ShipTravel.transitTicks(c.est()) : TravelCalculator.transitTicks(c.est());
            entries.add(new NavigationData.Entry(
                c.dest().key(), c.body().translationKey(), c.dest().type().name(), c.label(), c.body().system().toString(),
                mapRadius(c.body()), c.body().isMoon(), c.body().mapColor(), c.planet().tier(),
                c.est().ascent(), c.est().transfer(), c.est().descent(), c.est().docking(), c.est().interstellar(),
                c.est().fuel(), c.back().fuel(), supply.depots(), supply.fuelMb(),
                envPlanet.gravity(), envPlanet.temperature(), envPlanet.oxygen(), c.body().roles(),
                json(blockers, registries), json(warnings, registries), route == null ? "" : Component.Serializer.toJson(route, registries),
                duration, distance(origin, c.body())));
        }

        FlightPlan plan = ctx.plan();
        String engineName = stats.engineItem() == Items.AIR
            ? (ctx.hull().hasStockEngine() ? "item.starbound_frontier.stock_engine" : "nav.starbound_frontier.no_engine")
            : stats.engineItem().getDescriptionId();
        return new NavigationData(ctx.key(), ctx.crewed(), ctx.name(), ctx.hull().translationKey(), ctx.hull().rating(),
            origin == null ? "body.starbound_frontier.unknown" : origin.translationKey(), originOrbit,
            stats.dryMass(), stats.cargoMass(), fuelMb, stats.fuelCapacity(),
            fuel.isBlank() ? "" : BuiltInRegistries.FLUID.getKey(fuel.getType()).toString(), density, engineName,
            ctx.energy(), stats.batteryCapacity(), plan == null ? "" : plan.destination().key(),
            json(shipWarnings, registries), entries);
    }

    private static ResourceKey<Level> destinationDimension(Candidate c) {
        if (c.dest().type() == Destination.Type.DOCK) return c.dest().dock().map(GlobalPos::dimension).orElse(c.planet().dimension());
        return c.dest().isOrbital() ? c.planet().orbitIfPresent() : c.planet().dimension();
    }

    private static List<Component> blockers(ShipContext ctx, SpacecraftStats stats, Candidate c, double originGravity,
                                            CelestialBody origin, Set<String> disabled, DockRegistry docks, UUID shipId) {
        List<Component> out = new ArrayList<>();
        Component bodyName = Component.translatable(c.body().translationKey());
        if (disabled.contains(c.planet().dimension().location().toString())) out.add(Component.translatable("nav.starbound_frontier.block.disabled"));
        if (ctx.hull().rating() < c.planet().tier()) {
            out.add(Component.translatable("nav.starbound_frontier.block.rating", c.planet().tier(), ctx.hull().rating()));
        }
        if (!stats.hasEngine()) {
            out.add(Component.translatable(stats.engineItem() == Items.AIR && !ctx.hull().hasStockEngine()
                ? "nav.starbound_frontier.block.no_engine" : "nav.starbound_frontier.block.engine_failed"));
        }
        if (stats.requiredFuel() != null && ctx.fuelMb() > 0 && !ctx.fuel().is(stats.requiredFuel())) {
            out.add(Component.translatable("nav.starbound_frontier.block.wrong_fuel", Component.translatable(stats.engineItem().getDescriptionId())));
        }
        boolean landing = c.calcType() == Destination.Type.SURFACE;
        if (landing && c.body().heatShielding() > stats.heatProtection()) {
            out.add(Component.translatable("nav.starbound_frontier.block.heat", bodyName));
        }
        if (landing && c.body().radiationShielding() > stats.radiationProtection()) {
            out.add(Component.translatable("nav.starbound_frontier.block.radiation", bodyName));
        }
        if (ctx.crewed() && c.dest().type() == Destination.Type.SURFACE && !stats.landingGear()) {
            out.add(Component.translatable("nav.starbound_frontier.block.no_gear"));
        }
        if (c.dest().type() == Destination.Type.DOCK) {
            DockRegistry.Dock dock = c.dest().dock().map(docks::get).orElse(null);
            if (dock == null || (ctx instanceof RecordContext owned && !dock.owner().equals(owned.record().owner()))) {
                out.add(Component.translatable("nav.starbound_frontier.block.dock_gone"));
            }
            else if (dock.occupant() != null && !dock.occupant().equals(shipId)) out.add(Component.translatable("nav.starbound_frontier.block.dock_occupied"));
        }
        if (originGravity > 0 && stats.hasEngine() && stats.totalMass() > stats.liftAt(originGravity)) {
            out.add(Component.translatable("nav.starbound_frontier.block.lift", String.format("%.1f", stats.totalMass()),
                String.format("%.1f", stats.liftAt(originGravity)), Component.translatable(origin.translationKey())));
        }
        if (stats.totalMass() > ctx.hull().maxMass()) {
            out.add(Component.translatable("nav.starbound_frontier.block.structure", String.format("%.1f", stats.totalMass()),
                String.format("%.0f", ctx.hull().maxMass())));
        }
        if (ctx.crewed() && ctx.energy() < launchEnergy(stats)) {
            out.add(Component.translatable("nav.starbound_frontier.block.power", String.format("%,d", launchEnergy(stats))));
        }
        return out;
    }

    public static long launchEnergy(SpacecraftStats stats) {
        return CREWED_LAUNCH_ENERGY + stats.launchEnergy();
    }

    private static List<Component> shipWarnings(ShipContext ctx, SpacecraftStats stats) {
        List<Component> out = new ArrayList<>();
        SpacecraftLoadout loadout = ctx instanceof RecordContext rc ? rc.record().loadout()
            : ctx instanceof RocketContext rk ? com.starboundfrontier.spacecraft.SpacecraftHolder.of(rk.rocket()).sbf$getLoadout() : SpacecraftLoadout.EMPTY;
        for (int slot = 0; slot < ctx.hull().bays().size(); slot++) {
            boolean installed = loadout.get(slot) != Items.AIR || (slot == 0 && ctx.hull().hasStockEngine());
            if (installed && loadout.conditionOf(slot) < CONDITION_WARNING) {
                Component name = loadout.get(slot) == Items.AIR ? Component.translatable("item.starbound_frontier.stock_engine")
                    : Component.translatable(loadout.get(slot).getDescriptionId());
                out.add(Component.translatable("nav.starbound_frontier.warn.condition", name, loadout.conditionOf(slot) / 10));
            }
        }
        if (ctx instanceof RecordContext rc) {
            SpacecraftRecord r = rc.record();
            if (stats.oxygenCapacity() <= 0) out.add(Component.translatable("nav.starbound_frontier.warn.no_life_support"));
            else if (r.oxygenMb() < Interiors.OXYGEN_PER_SECOND * 600) out.add(Component.translatable("nav.starbound_frontier.warn.low_oxygen", r.oxygenMb()));
            if (stats.requiredFuel() != null && r.fuelMb() == 0) {
                out.add(Component.translatable("nav.starbound_frontier.warn.needs_cryo"));
            }
        }
        return out;
    }

    /** Suggests one verified refuelling stop (a known depot) that makes an out-of-reach destination possible. */
    private static Component route(Candidate target, List<Candidate> all, ShipContext ctx, SpacecraftStats stats, double density,
                                   FuelDepotRegistry depots, long fuelMb, Set<String> disabled, DockRegistry docks, UUID shipId,
                                   double originGravity, CelestialBody origin) {
        Candidate best = null;
        long bestTotal = Long.MAX_VALUE;
        long bestLeg = 0;
        long bestSupply = 0;
        for (Candidate stop : all) {
            if (stop == target || stop.est().fuel() > fuelMb) continue;
            if (!blockers(ctx, stats, stop, originGravity, origin, disabled, docks, shipId).isEmpty()) continue;
            FuelDepotRegistry.Supply supply = depots.supplyIn(destinationDimension(stop));
            if (supply.depots() == 0) continue; // only verified fuel counts
            TravelEstimate leg = TravelCalculator.estimate(stop.body(), stop.dest().isOrbital(), target.body(), target.calcType(), stats, density);
            if (leg.fuel() > stats.fuelCapacity() || leg.fuel() > supply.fuelMb() + (fuelMb - stop.est().fuel())) continue;
            long total = stop.est().fuel() + leg.fuel();
            if (total < bestTotal) {
                best = stop;
                bestTotal = total;
                bestLeg = leg.fuel();
                bestSupply = supply.fuelMb();
            }
        }
        if (best == null) return Component.translatable("nav.starbound_frontier.route.none");
        Component stopName = Component.translatable(best.body().translationKey()).copy()
            .append(best.label().isEmpty() ? Component.literal(" " + (best.dest().isOrbital()
                ? Component.translatable("screen.starbound_frontier.site.orbit").getString() : "")) : Component.literal(" · " + best.label()));
        return Component.translatable("nav.starbound_frontier.route.via", stopName, String.format("%,d", best.est().fuel()),
            String.format("%,d", bestLeg), String.format("%,d", bestSupply));
    }

    private static double mapRadius(CelestialBody body) {
        return body.parent().map(p -> {
            CelestialBody parent = CelestialBodies.INSTANCE.get(p);
            return parent == null ? body.orbitRadius() : parent.orbitRadius();
        }).orElse(body.orbitRadius());
    }

    /** Human-readable distance between two bodies (gameplay approximation). */
    static String distance(CelestialBody a, CelestialBody b) {
        if (a == null || b == null || a.dimension().equals(b.dimension())) return "—";
        if (!a.system().equals(b.system())) return "4.2 ly";
        boolean moonLink = a.parent().map(b.dimension()::equals).orElse(false) || b.parent().map(a.dimension()::equals).orElse(false);
        if (moonLink) return "384,000 km";
        double ra = mapRadius(a), rb = mapRadius(b);
        return String.format("%.2f AU", Math.max(0.01, Math.abs(ra - rb)));
    }

    private static List<String> json(List<Component> components, HolderLookup.Provider registries) {
        return components.stream().map(c -> Component.Serializer.toJson(c, registries)).toList();
    }

    private static ResourceKey<Level> key(ResourceLocation id) {
        return ResourceKey.create(Registries.DIMENSION, id);
    }

    // ------------------------------------------------------------------ courses

    public static Component setCourse(ServerPlayer player, Rocket rocket, String key) {
        return setCourse(player, contextFor(rocket), key);
    }

    /**
     * Validates and stores a course. An empty key clears it. A compatible course may be filed before the tank is full
     * (plan first, refuel after); launching is refused until the fuel is aboard.
     */
    public static Component setCourse(ServerPlayer player, ShipContext ctx, String key) {
        if (key.isEmpty()) {
            ctx.setPlan(null);
            return Component.translatable("message.starbound_frontier.course_cleared").withStyle(ChatFormatting.YELLOW);
        }
        NavigationData data = build(player, ctx);
        NavigationData.Entry entry = data.entries().stream().filter(e -> e.key().equals(key)).findFirst().orElse(null);
        Optional<Destination> destination = Destination.fromKey(key);
        if (entry == null || destination.isEmpty()) {
            return Component.translatable("message.starbound_frontier.course_invalid").withStyle(ChatFormatting.RED);
        }
        if (!entry.compatible()) {
            Component reason = Component.Serializer.fromJson(entry.blockers().getFirst(), player.server.registryAccess());
            return Component.translatable("message.starbound_frontier.course_blocked", reason).withStyle(ChatFormatting.RED);
        }
        ctx.setPlan(new FlightPlan(destination.get(), entry.fuelCost(), 0));
        Component name = FlightController.destinationName(destination.get());
        if (entry.fuelCost() > data.fuelMb()) {
            return Component.translatable("message.starbound_frontier.course_set_short", name,
                String.format("%,d", entry.fuelCost() - data.fuelMb())).withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable(ctx.crewed() ? "message.starbound_frontier.course_set_crewed" : "message.starbound_frontier.course_set", name)
            .withStyle(ChatFormatting.GREEN);
    }
}

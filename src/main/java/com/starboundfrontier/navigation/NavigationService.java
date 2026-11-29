package com.starboundfrontier.navigation;

import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Builds navigation-computer data and validates course selections. Server side only. */
public final class NavigationService {

    public static final double MAX_USE_DISTANCE_SQR = 8 * 8;

    private NavigationService() {}

    public static boolean canUse(ServerPlayer player, Rocket rocket) {
        if (!rocket.isAlive() || rocket.isLaunching() || rocket.hasLaunched()) return false;
        if (player.level() != rocket.level()) return false;
        return player.getVehicle() == rocket || player.distanceToSqr(rocket) <= MAX_USE_DISTANCE_SQR;
    }

    public static NavigationData build(ServerPlayer player, Rocket rocket) {
        MinecraftServer server = player.getServer();
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        SpacecraftStats stats = FlightController.stats(rocket);
        FluidResource fuel = FlightController.fuelResource(rocket);
        double density = FuelGrade.density(fuel);
        long fuelMb = FlightController.fuelMb(rocket);

        Optional<CelestialBodies.Site> originSite = CelestialBodies.INSTANCE.siteOf(rocket.level().dimension());
        CelestialBody origin = originSite.map(s -> CelestialBodies.INSTANCE.get(s.body())).orElse(null);
        boolean originOrbit = originSite.map(CelestialBodies.Site::orbit).orElse(false);
        Destination originDestination = origin == null ? null
            : originOrbit ? Destination.orbit(origin.dimension()) : Destination.surface(origin.dimension());

        Set<String> disabled = Arrays.stream(AdAstraConfig.disabledPlanets.split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        FuelDepotRegistry depots = FuelDepotRegistry.get(server);

        List<NavigationData.Entry> entries = new ArrayList<>();
        if (origin != null) {
            for (CelestialBody body : CelestialBodies.INSTANCE.all()) {
                Planet planet = AdAstraData.getPlanet(key(body.dimension()));
                if (planet == null) continue;
                double mapRadius = body.parent().map(p -> {
                    CelestialBody parent = CelestialBodies.INSTANCE.get(p);
                    return parent == null ? body.orbitRadius() : parent.orbitRadius();
                }).orElse(body.orbitRadius());

                List<Destination> candidates = new ArrayList<>();
                if (originOrbit || !body.dimension().equals(origin.dimension())) {
                    candidates.add(Destination.surface(body.dimension()));
                }
                Optional<ResourceKey<Level>> orbitKey = planet.orbit();
                List<SpaceStation> stations = List.of();
                if (orbitKey.isPresent()) {
                    candidates.add(Destination.orbit(body.dimension()));
                    ServerLevel orbitLevel = server.getLevel(orbitKey.get());
                    if (orbitLevel != null) {
                        stations = new ArrayList<>(SpaceStationHandler.getOwnedSpaceStations(player, orbitLevel));
                        for (SpaceStation station : stations) {
                            candidates.add(Destination.station(body.dimension(), station.position()));
                        }
                    }
                }

                for (Destination dest : candidates) {
                    TravelEstimate est = TravelCalculator.estimate(origin, originOrbit, body, dest.type(), stats, density);
                    TravelEstimate back = TravelCalculator.estimate(body, dest.isOrbital(), origin,
                        originDestination.type(), stats, density);
                    ResourceKey<Level> destDim = dest.isOrbital() ? planet.orbitIfPresent() : planet.dimension();
                    Planet envPlanet = Optional.ofNullable(AdAstraData.getPlanet(destDim)).orElse(planet);
                    FuelDepotRegistry.Supply supply = depots.supplyIn(destDim);
                    String stationName = dest.station().flatMap(pos -> findStation(stationsFor(server, player, planet), pos))
                        .map(s -> s.name().getString()).orElse("");
                    entries.add(new NavigationData.Entry(
                        dest.key(), body.translationKey(), dest.type().name(), stationName,
                        body.system().toString(), mapRadius, body.isMoon(), body.mapColor(),
                        planet.tier(), disabled.contains(planet.dimension().location().toString()),
                        est.ascent(), est.transfer(), est.descent(), est.docking(), est.interstellar(),
                        est.fuel(), back.fuel(), supply.depots(), supply.fuelMb(),
                        envPlanet.gravity(), envPlanet.temperature(), envPlanet.oxygen(), body.roles()));
                }
            }
        }

        FlightPlan plan = holder.sbf$getFlightPlan();
        String name = rocket.hasCustomName() ? rocket.getCustomName().getString() : "";
        String engineName = stats.engineItem() == net.minecraft.world.item.Items.AIR
            ? "item.starbound_frontier.stock_engine" : stats.engineItem().getDescriptionId();
        return new NavigationData(rocket.getId(), name, rocket.tier(),
            originDestination == null ? "" : originDestination.key(),
            origin == null ? "body.starbound_frontier.unknown" : origin.translationKey(), originOrbit,
            stats.dryMass(), stats.cargoMass(), fuelMb, stats.fuelCapacity(),
            fuel.isBlank() ? "" : BuiltInRegistries.FLUID.getKey(fuel.getType()).toString(), density, engineName,
            plan == null ? "" : plan.destination().key(), entries);
    }

    private static List<SpaceStation> stationsFor(MinecraftServer server, ServerPlayer player, Planet planet) {
        ServerLevel orbit = planet.orbit().map(server::getLevel).orElse(null);
        return orbit == null ? List.of() : new ArrayList<>(SpaceStationHandler.getOwnedSpaceStations(player, orbit));
    }

    private static Optional<SpaceStation> findStation(List<SpaceStation> stations, net.minecraft.world.level.ChunkPos pos) {
        return stations.stream().filter(s -> s.position().equals(pos)).findFirst();
    }

    private static ResourceKey<Level> key(ResourceLocation id) {
        return ResourceKey.create(Registries.DIMENSION, id);
    }

    /**
     * Validates and stores a course. An empty key clears the course. A course may be filed even if the rocket does
     * not yet hold enough fuel (so the player can plan first and then refuel); ignition is refused until it does.
     *
     * @return feedback to show the player
     */
    public static Component setCourse(ServerPlayer player, Rocket rocket, String key) {
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        if (key.isEmpty()) {
            holder.sbf$setFlightPlan(null);
            return Component.translatable("message.starbound_frontier.course_cleared").withStyle(ChatFormatting.YELLOW);
        }
        NavigationData data = build(player, rocket);
        NavigationData.Entry entry = data.entries().stream().filter(e -> e.key().equals(key)).findFirst().orElse(null);
        Optional<Destination> destination = Destination.fromKey(key);
        if (entry == null || destination.isEmpty()) {
            return Component.translatable("message.starbound_frontier.course_invalid").withStyle(ChatFormatting.RED);
        }
        if (!entry.tierOk(rocket.tier())) {
            return Component.translatable("message.starbound_frontier.course_tier", entry.tierRequired()).withStyle(ChatFormatting.RED);
        }
        holder.sbf$setFlightPlan(new FlightPlan(destination.get(), entry.fuelCost(), 0));
        Component name = FlightController.destinationName(destination.get());
        if (entry.fuelCost() > data.fuelMb()) {
            return Component.translatable("message.starbound_frontier.course_set_short", name,
                String.format("%,d", entry.fuelCost() - data.fuelMb())).withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("message.starbound_frontier.course_set", name).withStyle(ChatFormatting.GREEN);
    }
}

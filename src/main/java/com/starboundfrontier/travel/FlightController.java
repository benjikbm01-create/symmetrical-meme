package com.starboundfrontier.travel;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.handlers.LaunchingDimensionHandler;
import earth.terrarium.adastra.common.handlers.SpaceStationHandler;
import earth.terrarium.adastra.common.handlers.base.SpaceStation;
import earth.terrarium.adastra.common.planets.AdAstraData;
import earth.terrarium.adastra.common.utils.ModUtils;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Server-side authority for flights: computes the cost of a rocket's current flight plan, burns the fuel at
 * ignition, runs the travel state once the rocket leaves the atmosphere and performs the arrival using Ad Astra's own
 * landing routines (so landers, spawn-location memory and station docking behave exactly like stock Ad Astra).
 */
public final class FlightController {

    private FlightController() {}

    /** Survival players must file a flight plan; creative/spectator players keep Ad Astra's free destination menu. */
    public static boolean requiresFlightPlan(@Nullable Player player) {
        return player == null || !(player.isCreative() || player.isSpectator());
    }

    public static SpacecraftStats stats(Rocket rocket) {
        return SpacecraftStats.compute(rocket.tier(), SpacecraftHolder.of(rocket).sbf$getLoadout(),
            SpacecraftStats.cargoMass(rocket.inventory()));
    }

    /** Current fuel in the rocket in millibuckets. */
    public static long fuelMb(Rocket rocket) {
        return FluidAmounts.toMillibuckets(rocket.fluidContainer().getAmount(0));
    }

    public static FluidResource fuelResource(Rocket rocket) {
        return rocket.fluidContainer().getResource(0);
    }

    /** Estimate for flying this rocket from where it is now to {@code destination}. Empty if either end is unknown. */
    public static Optional<TravelEstimate> estimate(Rocket rocket, Destination destination) {
        Optional<CelestialBodies.Site> origin = CelestialBodies.INSTANCE.siteOf(rocket.level().dimension());
        if (origin.isEmpty()) return Optional.empty();
        CelestialBody from = CelestialBodies.INSTANCE.get(origin.get().body());
        CelestialBody to = CelestialBodies.INSTANCE.get(destination.body());
        if (from == null || to == null) return Optional.empty();
        return Optional.of(TravelCalculator.estimate(from, origin.get().orbit(), to, destination.type(), stats(rocket),
            FuelGrade.density(fuelResource(rocket))));
    }

    /**
     * Replacement for Ad Astra's flat launch cost. Burns exactly the fuel the filed flight plan needs.
     *
     * @return whether enough fuel was (or, when simulating, would be) available
     */
    public static boolean consumeFuelForPlan(Rocket rocket, FlightPlan plan, boolean simulate) {
        Optional<TravelEstimate> estimate = estimate(rocket, plan.destination());
        if (estimate.isEmpty()) return false;
        if (!stats(rocket).hasEngine()) return false; // engine at 0 % condition: repair before flying
        long needed = FluidAmounts.toPlatformAmount(estimate.get().fuel());
        CommonStorage<FluidResource> tank = rocket.fluidContainer();
        FluidResource resource = tank.getResource(0);
        if (resource.isBlank() || tank.getAmount(0) < needed) return false;
        if (simulate) return true;
        long extracted = tank.extract(resource, needed, false);
        if (extracted < needed) {
            // Should be impossible after the check above; refund to avoid destroying fuel.
            tank.insert(resource, extracted, false);
            return false;
        }
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        holder.sbf$setFlightPlan(plan.withBurned(estimate.get().fuel()));
        holder.sbf$setLoadout(holder.sbf$getLoadout().worn(com.starboundfrontier.spacecraft.HullType.forTier(rocket.tier()), true, false));
        return true;
    }

    /**
     * Called every tick while a rocket with a flight plan is above Ad Astra's atmosphere-leave height (this replaces
     * Ad Astra opening its planet-selection screen). Advances the travel state and lands when it completes.
     *
     * @return true if Starbound Frontier handled this tick (Ad Astra must not open its screen)
     */
    public static boolean tickAboveAtmosphere(Rocket rocket, ServerPlayer player) {
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        FlightPlan plan = holder.sbf$getFlightPlan();
        if (plan == null) return false;
        if (plan.destination().type() == Destination.Type.ORBIT) {
            // Generic orbit: hand over to Ad Astra's station screen (dock at / construct a station). Which orbit the
            // player may pick is restricted by ModUtilsMixin to the planned one.
            return false;
        }
        Optional<TravelEstimate> estimate = estimate(rocket, plan.destination());
        int total = estimate.map(TravelCalculator::transitTicks).orElse(60);
        int ticks = holder.sbf$getTransitTicks();
        if (ticks < 0) {
            ticks = 0;
            player.displayClientMessage(Component.translatable("message.starbound_frontier.transit.begin",
                destinationName(plan.destination())).withStyle(ChatFormatting.AQUA), false);
        }
        ticks++;
        holder.sbf$setTransitTicks(ticks);
        if (ticks % 10 == 0 || ticks == 1) {
            player.displayClientMessage(progressBar(plan.destination(), ticks, total), true);
        }
        if (ticks >= total) {
            arrive(rocket, player, plan);
        }
        return true;
    }

    private static Component progressBar(Destination destination, int ticks, int total) {
        int pct = Math.min(100, ticks * 100 / Math.max(1, total));
        int filled = pct / 5;
        String bar = "█".repeat(filled) + "░".repeat(20 - filled);
        return Component.translatable("message.starbound_frontier.transit.progress", destinationName(destination))
            .withStyle(ChatFormatting.AQUA)
            .append(Component.literal(" " + bar + " " + pct + "%").withStyle(ChatFormatting.WHITE));
    }

    public static Component destinationName(Destination destination) {
        Component body = Component.translatable(bodyKey(destination.body()));
        return switch (destination.type()) {
            case SURFACE -> body;
            case ORBIT -> Component.translatable("destination.starbound_frontier.orbit", body);
            case STATION -> Component.translatable("destination.starbound_frontier.station", body);
            case DOCK -> Component.translatable(destination.isOrbital() ? "destination.starbound_frontier.dock_orbit"
                : "destination.starbound_frontier.dock", body);
        };
    }

    public static String bodyKey(ResourceLocation body) {
        return "body." + body.getNamespace() + "." + body.getPath();
    }

    /** Performs the arrival exactly as Ad Astra's own land / land-on-station packets would. */
    public static void arrive(Rocket rocket, ServerPlayer player, FlightPlan plan) {
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        ServerLevel current = player.serverLevel();
        Destination destination = plan.destination();
        Planet planet = AdAstraData.getPlanet(ResourceKey.create(Registries.DIMENSION, destination.body()));
        if (planet == null) {
            StarboundFrontier.LOG.warn("Flight plan targets unknown planet {}; falling back to Ad Astra menu", destination.body());
            fallBackToMenu(rocket, player);
            return;
        }
        long fuelBefore = fuelMb(rocket);

        if (destination.type() == Destination.Type.STATION) {
            ServerLevel orbit = current.getServer().getLevel(planet.orbitIfPresent());
            ChunkPos pos = destination.station().orElse(null);
            boolean owned = orbit != null && pos != null && SpaceStationHandler.getOwnedSpaceStations(player, orbit)
                .stream().map(SpaceStation::position).anyMatch(pos::equals);
            if (!owned) {
                player.displayClientMessage(Component.translatable("message.starbound_frontier.station_missing").withStyle(ChatFormatting.RED), false);
                holder.sbf$setFlightPlan(new FlightPlan(Destination.orbit(destination.body()), plan.plannedFuel(), plan.burnedFuel()));
                fallBackToMenu(rocket, player);
                return;
            }
            holder.sbf$setFlightPlan(null);
            holder.sbf$setTransitTicks(-1);
            BlockPos middle = pos.getMiddleBlockPosition(AdAstraConfig.atmosphereLeave);
            ModUtils.land(player, orbit, new Vec3(middle.getX() - 0.5f, middle.getY(), middle.getZ() - 0.5f));
        } else {
            GlobalPos previous = LaunchingDimensionHandler.getSpawningLocation(player, current, planet).orElse(null);
            ServerLevel target = previous == null ? current.getServer().getLevel(planet.dimension())
                : current.getServer().getLevel(previous.dimension());
            if (target == null) {
                fallBackToMenu(rocket, player);
                return;
            }
            holder.sbf$setFlightPlan(null);
            holder.sbf$setTransitTicks(-1);
            CelestialBody landingBody = CelestialBodies.INSTANCE.get(destination.body());
            if (landingBody != null && landingBody.atmosphere() > 0.05) {
                holder.sbf$setLoadout(holder.sbf$getLoadout().worn(com.starboundfrontier.spacecraft.HullType.forTier(rocket.tier()), false, true));
            }
            LaunchingDimensionHandler.addSpawnLocation(player, current);
            BlockPos targetPos = previous != null ? previous.pos() : player.blockPosition();
            ModUtils.land(player, target, new Vec3(targetPos.getX(), AdAstraConfig.atmosphereLeave, targetPos.getZ()));
        }
        player.displayClientMessage(Component.translatable("message.starbound_frontier.arrived",
            destinationName(destination), String.format("%,d", fuelBefore)).withStyle(ChatFormatting.GREEN), false);
    }

    private static void fallBackToMenu(Rocket rocket, ServerPlayer player) {
        SpacecraftHolder.of(rocket).sbf$setTransitTicks(-1);
        rocket.openPlanetsScreen(player);
    }

    /**
     * Whether a player in a rocket may pick {@code target} in Ad Astra's planet menu. With a flight plan only the
     * planned body (its surface entry or its orbit/stations) may be chosen. Players without a plan (creative, or
     * rockets launched before this mod was installed) keep Ad Astra's normal rules so nobody is ever stranded.
     */
    public static boolean menuChoiceAllowed(Player player, Planet target) {
        if (!requiresFlightPlan(player)) return true;
        if (!(player.getVehicle() instanceof Rocket rocket)) return true;
        FlightPlan plan = SpacecraftHolder.of(rocket).sbf$getFlightPlan();
        if (plan == null) return true;
        ResourceLocation chosen = target.isSpace()
            ? target.getOrbitPlanet().map(ResourceKey::location).orElse(target.dimension().location())
            : target.dimension().location();
        return plan.destination().body().equals(chosen);
    }

    /**
     * Guard on {@link ModUtils#land}: an orbit flight plan (which did not pay for a descent) may only end in an orbital
     * dimension (dock at / construct a station), never on the surface.
     */
    public static boolean landingAllowed(ServerPlayer player, ServerLevel target) {
        if (!requiresFlightPlan(player)) return true;
        if (!(player.getVehicle() instanceof Rocket rocket)) return true;
        FlightPlan plan = SpacecraftHolder.of(rocket).sbf$getFlightPlan();
        if (plan == null) return true;
        return !plan.destination().isOrbital() || AdAstraData.isSpace(target.dimension());
    }

    public static Level levelOf(Rocket rocket) {
        return rocket.level();
    }
}

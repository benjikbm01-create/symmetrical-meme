package com.starboundfrontier.ship;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.dock.DockingClampBlock;
import com.starboundfrontier.interior.Interiors;
import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.navigation.NavigationService;
import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.travel.Destination;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FlightPlan;
import com.starboundfrontier.travel.TravelEstimate;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.common.planets.AdAstraData;
import earth.terrarium.adastra.common.registry.ModSoundEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Travel for crewed spacecraft. Launch is confirmed from the cockpit's navigation computer; the ship then exists only as
 * a record in transit while the crew walks around inside; on arrival its exterior sets down on the destination's
 * Docking Clamp (or open ground, with landing gear). Ticks only ships that are actually travelling.
 */
public final class ShipTravel {

    private ShipTravel() {}

    /** Travel-state length for crewed ships: long enough to walk around, never tedious (≈ 15 s – 50 s). */
    public static int transitTicks(TravelEstimate estimate) {
        double dv = estimate.transfer() + estimate.docking();
        return (int) Math.max(300, Math.min(1000, 300 + dv * 90));
    }

    // ------------------------------------------------------------------ launch

    public static Component launch(ServerPlayer player, SpacecraftRecord record) {
        if (!NavigationService.aboard(player, record)) return fail("message.starbound_frontier.board_first");
        if (!record.serviceable()) return fail("message.starbound_frontier.launch.not_parked");
        FlightPlan plan = record.plan();
        if (plan == null) return fail("message.starbound_frontier.no_course_crewed");
        NavigationData data = NavigationService.build(player, NavigationService.contextFor(record));
        NavigationData.Entry entry = data.entries().stream().filter(e -> e.key().equals(plan.destination().key())).findFirst().orElse(null);
        if (entry == null) return fail("message.starbound_frontier.course_invalid");
        if (!entry.compatible()) {
            return Component.translatable("message.starbound_frontier.course_blocked",
                Component.Serializer.fromJson(entry.blockers().getFirst(), player.server.registryAccess())).withStyle(ChatFormatting.RED);
        }
        if (entry.fuelCost() > record.fuelMb()) {
            return Component.translatable("message.starbound_frontier.launch.fuel", String.format("%,d", entry.fuelCost() - record.fuelMb()))
                .withStyle(ChatFormatting.RED);
        }
        long energy = NavigationService.launchEnergy(record.stats());
        // Commit: fuel, power, wear, clamp, travel state.
        record.tank().extract(record.fuel(), earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toPlatformAmount(entry.fuelCost()), false);
        record.setEnergy(record.energy() - energy);
        record.setLoadout(record.loadout().worn(record.hull(), true, false));
        ShipLocation from = record.location();
        ServerLevel fromLevel = player.server.getLevel(from.dimension());
        if (fromLevel != null && from.clamp() != null) DockingClampBlock.release(fromLevel, from.clamp(), record.id());
        SpacecraftEntity exterior = ShipExterior.find(player.server, record);
        if (exterior != null) exterior.startDeparture();
        record.setExteriorId(null);
        record.setLocation(from.inTransit());
        record.setPlan(null);
        record.setTransit(new SpacecraftRecord.Transit(plan.withBurned(entry.fuelCost()), 0, entry.durationTicks(), from));
        if (fromLevel != null) fromLevel.playSound(null, from.pos(), ModSoundEvents.ROCKET_LAUNCH.get(), SoundSource.BLOCKS, 6, 1);
        broadcast(player.server, record, Component.translatable("message.starbound_frontier.transit.begin",
            FlightController.destinationName(plan.destination())).withStyle(ChatFormatting.AQUA), false);
        sound(player.server, record, ModSoundEvents.ROCKET.get(), 0.6f, 0.8f);
        StarboundFrontier.LOG.info("[travel] {} launched for {} burning {} mB", record.name(), plan.destination().key(), entry.fuelCost());
        return Component.translatable("message.starbound_frontier.launch.ok").withStyle(ChatFormatting.GREEN);
    }

    private static Component fail(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.RED);
    }

    // ------------------------------------------------------------------ travel state

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(ShipTravel::tick);
    }

    /** Every 10 s: recover lost exteriors of parked ships that a player is near (loaded chunks only, never loads any). */
    private static void recoverNearbyExteriors(MinecraftServer server, SpacecraftRegistry registry) {
        for (SpacecraftRecord record : registry.all()) {
            ShipLocation loc = record.location();
            if (!loc.parked() || record.transit() != null) continue;
            ServerLevel level = server.getLevel(loc.dimension());
            if (level == null || level.players().isEmpty()) continue;
            if (level.getNearestPlayer(loc.pos().getX() + 0.5, loc.pos().getY(), loc.pos().getZ() + 0.5, 48, false) == null) continue;
            ShipExterior.ensure(level, record);
        }
    }

    /** How long before a surface landing the search area starts generating, off the server thread. */
    private static final int PRELOAD_TICKS = 150;
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> LANDING =
        net.minecraft.server.level.TicketType.create("starbound_frontier_landing",
            java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), PRELOAD_TICKS + 100);
    /** Search radius in blocks (the preloaded area covers it: 3 chunks each way). */
    private static final int LANDING_RADIUS = 48;

    /** Temporary region ticket (expires by itself) so the landing search never generates chunks synchronously. */
    private static void preloadLandingArea(MinecraftServer server, SpacecraftRecord.Transit transit) {
        Destination dest = transit.plan().destination();
        if (dest.type() != Destination.Type.SURFACE) return;
        Planet planet = AdAstraData.getPlanet(ResourceKey.create(Registries.DIMENSION, dest.body()));
        ServerLevel level = planet == null ? null : server.getLevel(planet.dimension());
        if (level == null) return;
        net.minecraft.world.level.ChunkPos center = new net.minecraft.world.level.ChunkPos(transit.from().pos());
        level.getChunkSource().addRegionTicket(LANDING, center, 3, center);
    }

    static void tick(MinecraftServer server) {
        SpacecraftRegistry registry = SpacecraftRegistry.get(server);
        if (server.getTickCount() % 200 == 37) recoverNearbyExteriors(server, registry);
        for (SpacecraftRecord record : registry.inTransit()) {
            SpacecraftRecord.Transit transit = record.transit();
            if (transit == null) continue;
            transit = transit.tick();
            record.setTransit(transit);
            if (transit.elapsed() % 20 == 0) {
                int pct = Math.min(100, transit.elapsed() * 100 / Math.max(1, transit.total()));
                int filled = pct / 5;
                broadcast(server, record, Component.translatable("message.starbound_frontier.transit.progress",
                        FlightController.destinationName(transit.plan().destination())).withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(" " + "█".repeat(filled) + "░".repeat(20 - filled) + " " + pct + "%").withStyle(ChatFormatting.WHITE)), true);
            }
            if (transit.elapsed() == Math.max(1, transit.total() - PRELOAD_TICKS)) preloadLandingArea(server, transit);
            if (transit.elapsed() >= transit.total()) arrive(server, record, transit);
        }
    }

    // ------------------------------------------------------------------ arrival

    public static void arrive(MinecraftServer server, SpacecraftRecord record, SpacecraftRecord.Transit transit) {
        Destination dest = transit.plan().destination();
        CelestialBody body = CelestialBodies.INSTANCE.get(dest.body());
        Planet planet = AdAstraData.getPlanet(ResourceKey.create(Registries.DIMENSION, dest.body()));
        boolean landed = false;
        boolean docked = false;
        Component where = FlightController.destinationName(dest);

        if (dest.type() == Destination.Type.DOCK && dest.dock().isPresent()) {
            GlobalPos clamp = dest.dock().get();
            ServerLevel level = server.getLevel(clamp.dimension());
            if (level != null) {
                level.getChunk(clamp.pos());
                if (level.getBlockState(clamp.pos()).getBlock() instanceof DockingClampBlock && DockingClampBlock.isFree(level, clamp.pos())) {
                    ShipExterior.spawn(level, record, Vec3.atBottomCenterOf(clamp.pos().above()), transit.from().yaw(), clamp.pos(), true);
                    DockingClampBlock.occupy(level, clamp.pos(), record);
                    docked = true;
                }
            }
        } else if (dest.type() == Destination.Type.SURFACE && planet != null && record.stats().landingGear()) {
            ServerLevel level = server.getLevel(planet.dimension());
            if (level != null) {
                BlockPos spot = landingSpot(level, record, transit.from());
                if (spot != null) {
                    ShipExterior.spawn(level, record, Vec3.atBottomCenterOf(spot), transit.from().yaw(), null, true);
                    landed = true;
                }
            }
        }

        if (!landed && !docked) {
            // Docking target gone/occupied or no safe ground: divert home rather than strand the crew.
            ServerLevel level = server.getLevel(transit.from().dimension());
            if (level != null) {
                level.getChunk(transit.from().pos());
                BlockPos clamp = transit.from().clamp();
                boolean clampOk = clamp != null && level.getBlockState(clamp).getBlock() instanceof DockingClampBlock && DockingClampBlock.isFree(level, clamp);
                ShipExterior.spawn(level, record, Vec3.atBottomCenterOf(transit.from().pos()), transit.from().yaw(), clampOk ? clamp : null, true);
                if (clampOk) DockingClampBlock.occupy(level, clamp, record);
            }
            // The landing never happened: the fuel for it was not spent (refund, clamped to the tank).
            long refund = Math.min(transit.plan().burnedFuel(), Math.max(0, record.fuelCapacity() - record.fuelMb()));
            if (refund > 0 && !record.fuel().isBlank()) {
                record.tank().insert(record.fuel(), earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toPlatformAmount(refund), false);
            }
            record.setTransit(null);
            broadcast(server, record, Component.translatable("message.starbound_frontier.transit.diverted", where).withStyle(ChatFormatting.GOLD), false);
            sound(server, record, SoundEvents.NOTE_BLOCK_BASS.value(), 1, 0.5f);
            return;
        }

        boolean atmospheric = body != null && body.atmosphere() > 0.05 && dest.type() == Destination.Type.SURFACE
            || body != null && body.atmosphere() > 0.05 && dest.type() == Destination.Type.DOCK && !dest.isOrbital();
        if (atmospheric) record.setLoadout(record.loadout().worn(record.hull(), false, true));
        record.setTransit(null);
        broadcast(server, record, Component.translatable(docked ? "message.starbound_frontier.transit.docked" : "message.starbound_frontier.transit.landed",
            where, String.format("%,d", record.fuelMb())).withStyle(ChatFormatting.GREEN), false);
        sound(server, record, docked ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
        StarboundFrontier.LOG.info("[travel] {} arrived at {} ({}), {} mB left", record.name(), dest.key(), docked ? "docked" : "landed", record.fuelMb());
    }

    /** Open, solid ground near the ship's previous x/z (spiral search), or null. Loads only the needed chunks once. */
    @Nullable
    private static BlockPos landingSpot(ServerLevel level, SpacecraftRecord record, ShipLocation from) {
        int bx = from.pos().getX();
        int bz = from.pos().getZ();
        level.getChunk(bx >> 4, bz >> 4); // at most one synchronous load: the centre (normally already preloaded)
        for (int r = 0; r <= LANDING_RADIUS; r += 8) {
            for (int dx = -r; dx <= r; dx += 8) {
                for (int dz = -r; dz <= r; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = bx + dx, z = bz + dz;
                    if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) continue; // not generated yet: skip
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos pos = new BlockPos(x, y, z);
                    if (y <= level.getMinBuildHeight() + 1 || !level.getBlockState(pos.below()).isSolid()) continue;
                    if (!level.getFluidState(pos.below()).isEmpty()) continue;
                    AABB box = com.starboundfrontier.registry.SBEntities.forHull(record.hull()).getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos));
                    if (level.noCollision(box)) return pos;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ crew feedback

    /** Players currently inside this ship's interior. */
    public static List<ServerPlayer> crew(MinecraftServer server, SpacecraftRecord record) {
        ServerLevel interior = server.getLevel(Interiors.DIMENSION);
        if (interior == null) return List.of();
        return interior.players().stream().filter(p -> record.equals(Interiors.recordAt(server, p.blockPosition()))).toList();
    }

    private static void broadcast(MinecraftServer server, SpacecraftRecord record, Component message, boolean actionBar) {
        for (ServerPlayer p : crew(server, record)) p.displayClientMessage(message, actionBar);
    }

    private static void sound(MinecraftServer server, SpacecraftRecord record, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer p : crew(server, record)) p.playNotifySound(sound, SoundSource.BLOCKS, volume, pitch);
    }
}

package com.starhaven.ship;

import com.starhaven.Starhaven;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.space.Destination;
import com.starhaven.space.Docks;
import com.starhaven.space.KnownWreck;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stage 7K: the Stage 7C derelict satellites ({@code geology.OrbitalWreck}) without local flight. A wreck becomes a
 * destination once a player has <em>sighted</em> it: anyone in a staging orbit within {@link #SIGHT_RANGE} blocks of
 * one (aboard a ship, on a station or on a spacewalk) records it ({@link KnownWreck} in {@link SpaceData}), with a
 * message. From then on Navigation's Surface tab in that orbit lists it for them, and a short timed hop (countdown,
 * lift-off, the lane, the descent burn) takes the ship to a free spot beside it, where it keeps station; the last few
 * blocks are a tethered spacewalk. Only sighted wrecks are listed: Navigation never reveals one nobody has seen.
 */
public final class Derelicts {

    /** How close a player must come to a wreck to sight it (its beacon light is plain to see at this range). */
    public static final int SIGHT_RANGE = 96;
    /** A wreck closer than this is reached on a tether (or by ground maneuvering), not by a trip. */
    public static final int MIN_DISTANCE = 24;
    /** How far from the wreck's barrel the ship keeps station: these rings are tried, nearest first. */
    static final int[] PARK_RINGS = {12, 16, 20, 26};
    private static final int INTERVAL = 40;

    private Derelicts() {}

    // ------------------------------------------------------------------ sighting

    /** Server tick: every two seconds, everyone in an orbit looks around for wrecks. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 13) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !(p.level() instanceof ServerLevel level) || !Planets.isOrbit(level)) continue;
            look(p, level);
        }
    }

    /** Records every wreck within sight of {@code p} (only loaded chunks; the barrel is the wreck's block entity). */
    public static int look(ServerPlayer p, ServerLevel level) {
        int found = 0, r = (SIGHT_RANGE >> 4) + 1;
        ChunkPos c = p.chunkPosition();
        long range = (long) SIGHT_RANGE * SIGHT_RANGE;
        List<BlockPos> seen = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(c.x + dx, c.z + dz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof BarrelBlockEntity && be.getBlockPos().distSqr(p.blockPosition()) <= range) seen.add(be.getBlockPos());
                }
            }
        }
        for (BlockPos pos : seen) if (isWreck(level, pos) && record(p, level, pos)) found++;
        return found;
    }

    /** Whether the barrel at {@code barrel} is the heart of a derelict satellite (its hull above or below it). */
    public static boolean isWreck(Level level, BlockPos barrel) {
        return level.getBlockState(barrel.above()).is(DeepSpaceBlocks.DERELICT_HULL) || level.getBlockState(barrel.below()).is(DeepSpaceBlocks.DERELICT_HULL);
    }

    /** {@code p} sights the wreck at {@code barrel}: true if it is new to them (they are told; Navigation lists it now). */
    public static boolean record(ServerPlayer p, ServerLevel level, BlockPos barrel) {
        SpaceData data = SpaceData.get(level.getServer());
        KnownWreck w = data.wreckAt(level.dimension(), barrel);
        if (w == null) w = data.addWreck(level.dimension(), barrel);
        if (!w.seenBy.add(p.getUUID())) return false;
        data.setDirty();
        int dist = (int) Math.round(Math.sqrt(barrel.distSqr(p.blockPosition())));
        p.displayClientMessage(Component.translatable("trip.starhaven.wreck_sighted", dist).withStyle(ChatFormatting.AQUA), false);
        com.starhaven.guide.Hints.show(p, "derelict_sighted");
        Starhaven.LOG.info("[flight] {} sighted derelict {} at {} in {} ({} blocks)", p.getGameProfile().getName(), w.id,
            barrel.toShortString(), level.dimension().location(), dist);
        return true;
    }

    // ------------------------------------------------------------------ trips

    /** The wrecks this pilot has sighted in the orbit the ship is in, nearest first. */
    public static List<LocalTrips.Trip> trips(SkylarkEntity ship, @Nullable ServerPlayer pilot) {
        List<LocalTrips.Trip> out = new ArrayList<>();
        if (pilot == null || !(ship.level() instanceof ServerLevel level) || !Planets.isOrbit(level)) return out;
        for (KnownWreck w : SpaceData.get(level.getServer()).wrecks()) {
            if (w.dimension.equals(level.dimension()) && w.seenBy(pilot.getUUID())) out.add(trip(ship, w));
        }
        out.sort(Comparator.comparingInt(LocalTrips.Trip::distance));
        return out;
    }

    /** The hop to {@code w}: distance-based fuel and time like a pad trip, aimed at a spot beside it. */
    public static LocalTrips.Trip trip(SkylarkEntity ship, KnownWreck w) {
        ServerLevel level = (ServerLevel) ship.level();
        Planet here = ship.planet();
        int dist = LocalTrips.distance(ship.position(), w.pos.getX() + 0.5, w.pos.getZ() + 0.5);
        int fuel = LocalTrips.padFuel(ship.stats(), here, Planets.gravity(level), dist);
        Component problem = null;
        if (dist < MIN_DISTANCE) problem = Component.translatable("trip.starhaven.wreck_close", MIN_DISTANCE);
        else if (dist > LocalTrips.REGION_MAX_DISTANCE) problem = Component.translatable("trip.starhaven.region_too_far", String.format("%,d", LocalTrips.REGION_MAX_DISTANCE));
        else if (level.isLoaded(w.pos) && !isWreck(level, w.pos)) problem = Component.translatable("trip.starhaven.wreck_gone");
        if (problem == null) problem = Travel.shipProblem(ship.travelInfo(), fuel);
        return new LocalTrips.Trip(LocalTrips.Kind.WRECK, Destination.wreck(here, w, nominal(w, ship.position())),
            Component.translatable("trip.starhaven.wreck_name", w.id), fuel, LocalTrips.padTicks(dist), dist, problem);
    }

    /** The spot the ship aims for: {@link #PARK_RINGS}[1] blocks from the wreck on the side facing the ship, a block below it. */
    static BlockPos nominal(KnownWreck w, Vec3 from) {
        double dx = from.x - (w.pos.getX() + 0.5), dz = from.z - (w.pos.getZ() + 0.5), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1) { dx = 1; d = 1; }
        int ring = PARK_RINGS[1];
        return w.pos.offset((int) Math.round(dx / d * ring), -1, (int) Math.round(dz / d * ring));
    }

    /**
     * A free spot beside the wreck for a ship of this class: open space for the whole hull on rings of
     * {@link #PARK_RINGS} blocks round it (the side facing where the ship comes from first), at the wreck's height so
     * the hatch looks across at it. Null if every spot is blocked (the caller falls back to free space nearby).
     */
    @Nullable
    public static BlockPos parkSpot(ServerLevel level, KnownWreck w, ShipClass c, @Nullable Entity self, Vec3 from) {
        double base = Math.atan2(from.z - (w.pos.getZ() + 0.5), from.x - (w.pos.getX() + 0.5));
        for (int ring : PARK_RINGS) {
            for (int k = 0; k < 16; k++) {
                int step = (k + 1) / 2 * (k % 2 == 0 ? 1 : -1);   // 0, -1, +1, -2, +2 ... around from the near side
                double a = base + step * Math.PI / 8;
                BlockPos at = w.pos.offset((int) Math.round(Math.cos(a) * ring), -1, (int) Math.round(Math.sin(a) * ring));
                level.getChunk(at.getX() >> 4, at.getZ() >> 4);
                AABB box = Docks.footprint(Vec3.atBottomCenterOf(at), 0, c, Docks.padHeight(c) + 1).inflate(1);
                if (!level.noCollision(box)) continue;
                if (!level.getEntities(self, box).isEmpty()) continue;
                return at;
            }
        }
        return null;
    }
}

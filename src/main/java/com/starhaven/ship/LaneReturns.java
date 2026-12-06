package com.starhaven.ship;

import com.starhaven.Starhaven;
import com.starhaven.data.DataVersions;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Stage 7K: nobody is ever left behind in the transit lane. A spacecraft's crew is saved with it, and a crew member
 * who was offline when the ship left the lane (two players aboard, one of them away while the other finished the
 * crossing) is recorded here with where the ship landed. When they log in and find themselves in the lane with no ship
 * near, they are put down beside it (or, with no record, at their respawn point). Saved in the overworld's data folder
 * ({@code starhaven_lane_returns}, versioned).
 */
public final class LaneReturns extends SavedData {

    private static final String NAME = "starhaven_lane_returns";
    /** Ticks after a login before the check (the lane's ship loads with its chunk a moment after the player). */
    private static final int DELAY = 40;

    private record Spot(ResourceKey<Level> dimension, BlockPos pos) {}

    private final Map<UUID, Spot> spots = new HashMap<>();
    private static final Map<UUID, Integer> PENDING = new HashMap<>();

    public static LaneReturns get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(LaneReturns::new, LaneReturns::load, null), NAME);
    }

    /** A crew member who was not aboard when their ship left the lane: they come back beside it. */
    public static void record(MinecraftServer server, UUID player, ResourceKey<Level> dimension, BlockPos at) {
        LaneReturns r = get(server);
        r.spots.put(player, new Spot(dimension, at.immutable()));
        r.setDirty();
        Starhaven.LOG.info("[flight] crew member {} was not aboard when the ship left the lane: will come back at {} in {}",
            player, at.toShortString(), dimension.location());
    }

    /** Whether (x, z) is in the transit lanes' part of the interiors dimension (see {@link SkylarkEntity#lanePosition}). */
    public static boolean inLaneArea(double x, double z) {
        return x < -2_999_000 && z < -2_999_000;
    }

    public static void onJoin(ServerPlayer player) {
        PENDING.put(player.getUUID(), DELAY);
    }

    /** Every server tick: the checks due for players who logged in a moment ago. */
    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Integer>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            int left = e.getValue() - 1;
            if (left > 0) {
                e.setValue(left);
                continue;
            }
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null) check(p);
        }
    }

    private static void check(ServerPlayer p) {
        LaneReturns r = get(p.server);
        Spot spot = r.spots.get(p.getUUID());
        boolean stranded = p.getVehicle() == null && Planets.isInterior(p.level()) && inLaneArea(p.getX(), p.getZ())
            && p.level().getEntitiesOfClass(SkylarkEntity.class, new AABB(p.blockPosition()).inflate(48)).isEmpty();
        if (!stranded) {
            if (spot != null && p.getVehicle() != null) {   // back aboard some other way: the record is spent
                r.spots.remove(p.getUUID());
                r.setDirty();
            }
            return;
        }
        ServerLevel to = spot == null ? null : p.server.getLevel(spot.dimension());
        BlockPos at;
        if (to != null) {
            at = beside(to, spot.pos());
        } else {
            to = p.server.getLevel(p.getRespawnDimension());
            if (to == null) to = p.server.overworld();
            BlockPos respawn = p.getRespawnPosition();
            at = respawn != null && to.dimension() == p.getRespawnDimension() ? respawn : to.getSharedSpawnPos();
            at = beside(to, at);
        }
        p.fallDistance = 0;
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.teleportTo(to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.displayClientMessage(Component.translatable("message.starhaven.lane_return").withStyle(net.minecraft.ChatFormatting.AQUA), false);
        r.spots.remove(p.getUUID());
        r.setDirty();
        Starhaven.LOG.info("[flight] {} logged in in the transit lane after their ship had left: put down at {} in {}",
            p.getGameProfile().getName(), at.toShortString(), to.dimension().location());
    }

    /** A standing spot a few blocks from {@code pos} (beside a ship, not under it), on the surface. */
    private static BlockPos beside(ServerLevel level, BlockPos pos) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (Planets.isOrbit(level)) return pos.offset(4, 0, 0);
        for (int[] o : new int[][]{{5, 0}, {-5, 0}, {0, 6}, {0, -6}, {0, 0}}) {
            int x = pos.getX() + o[0], z = pos.getZ() + o[1];
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y > level.getMinBuildHeight() + 1 && level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return new BlockPos(x, y, z);
        }
        return pos;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DataVersions.write(tag);
        CompoundTag all = new CompoundTag();
        spots.forEach((id, s) -> {
            CompoundTag one = new CompoundTag();
            one.putString("Dimension", s.dimension().location().toString());
            one.put("Pos", NbtUtils.writeBlockPos(s.pos()));
            all.put(id.toString(), one);
        });
        tag.put("Spots", all);
        return tag;
    }

    private static LaneReturns load(CompoundTag tag, HolderLookup.Provider registries) {
        LaneReturns r = new LaneReturns();
        CompoundTag all = tag.getCompound("Spots");
        for (String key : all.getAllKeys()) {
            CompoundTag one = all.getCompound(key);
            ResourceLocation dim = ResourceLocation.tryParse(one.getString("Dimension"));
            var pos = NbtUtils.readBlockPos(one, "Pos");
            if (dim == null || pos.isEmpty()) continue;
            try {
                r.spots.put(UUID.fromString(key), new Spot(ResourceKey.create(Registries.DIMENSION, dim), pos.get()));
            } catch (IllegalArgumentException ignored) {
                // not a player id: skip
            }
        }
        return r;
    }
}

package com.starhaven.explore;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.network.ModNetwork;
import com.starhaven.space.Dock;
import com.starhaven.space.SpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What a player can navigate by in one dimension: their Survey Beacons, the last known spot of every vehicle and
 * spacecraft, habitats, docks and the sites they have already explored. Nothing undiscovered is ever listed. Sent to
 * players every two seconds for the HUD compass and the PDA map.
 */
public final class Waypoints extends SavedData {

    public enum Kind { BEACON, VEHICLE, SHIP, HABITAT, DOCK, SITE }

    public record Beacon(String name, int colour) {}

    public record Tracked(BlockPos pos, Kind kind, String name) {}

    private final Map<BlockPos, Beacon> beacons = new LinkedHashMap<>();
    private final Map<UUID, Tracked> tracked = new LinkedHashMap<>();

    public static Waypoints get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Waypoints::new, Waypoints::load, null), "starhaven_waypoints");
    }

    public void setBeacon(BlockPos pos, String name, int colour) {
        beacons.put(pos.immutable(), new Beacon(name, colour));
        setDirty();
    }

    public void removeBeacon(BlockPos pos) {
        if (beacons.remove(pos) != null) setDirty();
    }

    public int beaconCount() {
        return beacons.size();
    }

    /** Vehicles and spacecraft report where they are (every few seconds while loaded). */
    public void track(UUID id, BlockPos pos, Kind kind, String name) {
        Tracked old = tracked.get(id);
        if (old != null && old.pos().closerThan(pos, 2) && old.name().equals(name)) return;
        tracked.put(id, new Tracked(pos.immutable(), kind, name));
        setDirty();
    }

    public void forget(UUID id) {
        if (tracked.remove(id) != null) setDirty();
    }

    /** Everything this player may see here, as a tag for the client. */
    public static CompoundTag collect(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Waypoints w = get(level);
        ListTag list = new ListTag();
        w.beacons.forEach((pos, b) -> list.add(point(b.name(), b.colour(), Kind.BEACON, pos)));
        w.tracked.values().forEach(t -> list.add(point(t.name(), t.kind() == Kind.VEHICLE ? 0xF2922E : 0x6FD2E8, t.kind(), t.pos())));
        HabitatManager.get(level).habitatCentres().forEach(c -> list.add(point("", 0xE8EEF2, Kind.HABITAT, c)));
        for (Dock d : SpaceData.get(player.server).docks()) {
            if (d.dimension.equals(level.dimension())) list.add(point(d.name, 0x2FB3A6, Kind.DOCK, d.pos));
        }
        for (String id : com.starhaven.discovery.Discoveries.all(player)) {
            BlockPos site = siteOf(id, level);
            if (site != null) list.add(point("", 0xC9A0FF, Kind.SITE, site));
        }
        CompoundTag tag = new CompoundTag();
        tag.put("points", list);
        return tag;
    }

    /** Explored sites are remembered as "site_x_z" (Moon) and "mars_site_x_z" (Mars); orbital survey finds as
     *  "survey_<dimension path>_x_z" (approximate positions, shown in another colour by the caller). */
    private static BlockPos siteOf(String id, ServerLevel level) {
        String survey = "survey_" + level.dimension().location().getPath() + "_";
        if (id.startsWith(survey)) {
            String[] p = id.substring(survey.length()).split("_");
            if (p.length == 2) {
                try {
                    int x = Integer.parseInt(p[0]), z = Integer.parseInt(p[1]);
                    return new BlockPos(x, level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? 64
                        : level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z), z);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        boolean mars = com.starhaven.world.Planets.isMars(level);
        String prefix = mars ? "mars_site_" : "site_";
        if (!id.startsWith(prefix) || !mars && !level.dimension().equals(com.starhaven.world.Planets.MOON_KEY)) return null;
        String[] p = id.substring(prefix.length()).split("_");
        if (p.length != 2) return null;
        try {
            int x = Integer.parseInt(p[0]), z = Integer.parseInt(p[1]);
            return new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z), z);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static CompoundTag point(String name, int colour, Kind kind, BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putString("n", name);
        t.putInt("c", colour);
        t.putInt("k", kind.ordinal());
        t.putInt("x", pos.getX());
        t.putInt("y", pos.getY());
        t.putInt("z", pos.getZ());
        return t;
    }

    public static void tick(net.minecraft.server.MinecraftServer server) {
        if (server.getTickCount() % 40 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new ModNetwork.Waypoints(collect(p)));
        }
    }

    // ------------------------------------------------------------------ persistence

    private static Waypoints load(CompoundTag tag, HolderLookup.Provider registries) {
        Waypoints w = new Waypoints();
        for (Tag t : tag.getList("Beacons", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            NbtUtils.readBlockPos(c, "Pos").ifPresent(p -> w.beacons.put(p, new Beacon(c.getString("Name"), c.getInt("Colour"))));
        }
        for (Tag t : tag.getList("Tracked", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            NbtUtils.readBlockPos(c, "Pos").ifPresent(p -> w.tracked.put(c.getUUID("Id"),
                new Tracked(p, Kind.values()[Math.max(0, Math.min(Kind.values().length - 1, c.getInt("Kind")))], c.getString("Name"))));
        }
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag b = new ListTag();
        beacons.forEach((pos, beacon) -> {
            CompoundTag c = new CompoundTag();
            c.put("Pos", NbtUtils.writeBlockPos(pos));
            c.putString("Name", beacon.name());
            c.putInt("Colour", beacon.colour());
            b.add(c);
        });
        tag.put("Beacons", b);
        ListTag t = new ListTag();
        tracked.forEach((id, tr) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", id);
            c.put("Pos", NbtUtils.writeBlockPos(tr.pos()));
            c.putInt("Kind", tr.kind().ordinal());
            c.putString("Name", tr.name());
            t.add(c);
        });
        tag.put("Tracked", t);
        return tag;
    }
}

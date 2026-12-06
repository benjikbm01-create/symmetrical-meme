package com.starhaven.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * World-wide registry of stations, docking ports and large vessels (stored with the Overworld's data, so it is always
 * available without loading the places it describes).
 */
public final class SpaceData extends SavedData {

    private static final String NAME = "starhaven_space";
    /** Stations in one orbit are founded this far apart along X. */
    public static final int STATION_SPACING = 2048;
    public static final int STATION_Y = 100;

    private final Map<Integer, Station> stations = new LinkedHashMap<>();
    private final Map<Integer, Dock> docks = new LinkedHashMap<>();
    private final Map<Integer, VesselRecord> vessels = new LinkedHashMap<>();
    private int nextStation = 1, nextDock = 1, nextVessel = 1, nextCell = 0, nextWreck = 1;
    /** Stage 7K: derelict satellites someone has sighted (optional data; none in older worlds). */
    private final Map<Integer, KnownWreck> wrecks = new LinkedHashMap<>();
    /** Stage 5: a Deep-Space Relay has finished aligning somewhere on this server (a permanent world fact). */
    private boolean relayAligned;

    public boolean relayAligned() {
        return relayAligned;
    }

    public void setRelayAligned() {
        if (relayAligned) return;
        relayAligned = true;
        setDirty();
    }
    private final Map<String, Integer> stationSlots = new LinkedHashMap<>();

    public static SpaceData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(SpaceData::new, SpaceData::load, null), NAME);
    }

    // ------------------------------------------------------------------ stations

    public Collection<Station> stations() {
        return stations.values();
    }

    @Nullable
    public Station station(int id) {
        return stations.get(id);
    }

    /** Reserves a fresh, empty spot in an orbit and records the station. */
    public Station createStation(String orbit, String name, long gameTime) {
        int slot = stationSlots.getOrDefault(orbit, 0);
        stationSlots.put(orbit, slot + 1);
        Station s = new Station(nextStation++, name, orbit, new BlockPos(slot * STATION_SPACING, STATION_Y, 0), gameTime);
        stations.put(s.id, s);
        setDirty();
        return s;
    }

    public void renameStation(Station s, String name) {
        s.name = name;
        setDirty();
    }

    @Nullable
    public Station nearestStation(String orbit, BlockPos pos) {
        Station best = null;
        double bestD = Double.MAX_VALUE;
        for (Station s : stations.values()) {
            if (!s.orbit.equals(orbit)) continue;
            double d = s.centre.distSqr(pos);
            if (d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    // ------------------------------------------------------------------ docks

    public Collection<Dock> docks() {
        return docks.values();
    }

    @Nullable
    public Dock dock(int id) {
        return docks.get(id);
    }

    @Nullable
    public Dock dockAt(ResourceKey<Level> dimension, BlockPos pos) {
        for (Dock d : docks.values()) if (d.dimension.equals(dimension) && d.pos.equals(pos)) return d;
        return null;
    }

    public List<Dock> docksOf(int station) {
        List<Dock> out = new ArrayList<>();
        for (Dock d : docks.values()) if (d.station == station) out.add(d);
        return out;
    }

    public Dock addDock(String name, ResourceKey<Level> dimension, BlockPos pos, Direction facing, int station) {
        Dock existing = dockAt(dimension, pos);
        if (existing != null) return existing;
        Dock d = new Dock(nextDock++, name, dimension, pos, facing, station);
        docks.put(d.id, d);
        setDirty();
        return d;
    }

    public void removeDock(Dock d) {
        docks.remove(d.id);
        for (VesselRecord v : vessels.values()) if (v.dockedAt == d.id) v.dockedAt = -1;
        setDirty();
    }

    public void touch() {
        setDirty();
    }

    // ------------------------------------------------------------------ vessels

    public Collection<VesselRecord> vessels() {
        return vessels.values();
    }

    @Nullable
    public VesselRecord vessel(int id) {
        return vessels.get(id);
    }

    @Nullable
    public VesselRecord vesselByCell(int cell) {
        for (VesselRecord v : vessels.values()) if (v.cell == cell) return v;
        return null;
    }

    public VesselRecord createVessel(String name, ShipClass shipClass) {
        VesselRecord v = new VesselRecord(nextVessel++, name, shipClass, nextCell++);
        vessels.put(v.id, v);
        setDirty();
        return v;
    }

    // ------------------------------------------------------------------ sighted derelicts (Stage 7K)

    public Collection<KnownWreck> wrecks() {
        return wrecks.values();
    }

    @Nullable
    public KnownWreck wreck(int id) {
        return wrecks.get(id);
    }

    @Nullable
    public KnownWreck wreckAt(ResourceKey<Level> dimension, BlockPos pos) {
        for (KnownWreck w : wrecks.values()) if (w.dimension.equals(dimension) && w.pos.equals(pos)) return w;
        return null;
    }

    public KnownWreck addWreck(ResourceKey<Level> dimension, BlockPos pos) {
        KnownWreck w = new KnownWreck(nextWreck++, dimension, pos);
        wrecks.put(w.id, w);
        setDirty();
        return w;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag s = new ListTag(), d = new ListTag(), v = new ListTag();
        stations.values().forEach(x -> s.add(x.save()));
        docks.values().forEach(x -> d.add(x.save()));
        vessels.values().forEach(x -> v.add(x.save(registries)));
        tag.put("Stations", s);
        tag.put("Docks", d);
        tag.put("Vessels", v);
        tag.putInt("NextStation", nextStation);
        tag.putInt("NextDock", nextDock);
        tag.putInt("NextVessel", nextVessel);
        tag.putInt("NextCell", nextCell);
        tag.putBoolean("RelayAligned", relayAligned);
        if (!wrecks.isEmpty()) {
            ListTag w = new ListTag();
            wrecks.values().forEach(x -> w.add(x.save()));
            tag.put("Wrecks", w);
            tag.putInt("NextWreck", nextWreck);
        }
        CompoundTag slots = new CompoundTag();
        stationSlots.forEach(slots::putInt);
        tag.put("StationSlots", slots);
        return tag;
    }

    public static SpaceData load(CompoundTag tag, HolderLookup.Provider registries) {
        SpaceData data = new SpaceData();
        for (Tag t : tag.getList("Stations", Tag.TAG_COMPOUND)) { Station x = Station.load((CompoundTag) t); data.stations.put(x.id, x); }
        for (Tag t : tag.getList("Docks", Tag.TAG_COMPOUND)) { Dock x = Dock.load((CompoundTag) t); data.docks.put(x.id, x); }
        boolean upgraded = false;
        for (Tag t : tag.getList("Vessels", Tag.TAG_COMPOUND)) {
            // an older record converts once as it loads; the store must then be saved, or it would convert again
            upgraded |= com.starhaven.data.DataVersions.read((CompoundTag) t) < com.starhaven.data.DataVersions.CURRENT;
            VesselRecord x = VesselRecord.load((CompoundTag) t, registries);
            data.vessels.put(x.id, x);
        }
        data.nextStation = Math.max(1, tag.getInt("NextStation"));
        data.nextDock = Math.max(1, tag.getInt("NextDock"));
        data.nextVessel = Math.max(1, tag.getInt("NextVessel"));
        data.nextCell = tag.getInt("NextCell");
        data.relayAligned = tag.getBoolean("RelayAligned");   // absent in older worlds: not aligned yet
        for (Tag t : tag.getList("Wrecks", Tag.TAG_COMPOUND)) { KnownWreck x = KnownWreck.load((CompoundTag) t); data.wrecks.put(x.id, x); }   // 7K, optional
        data.nextWreck = Math.max(1, tag.getInt("NextWreck"));
        CompoundTag slots = tag.getCompound("StationSlots");
        for (String k : slots.getAllKeys()) data.stationSlots.put(k, slots.getInt(k));
        if (upgraded) data.setDirty();
        return data;
    }
}

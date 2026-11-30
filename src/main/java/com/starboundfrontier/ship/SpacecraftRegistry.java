package com.starboundfrontier.ship;

import com.starboundfrontier.spacecraft.HullType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * All crewed spacecraft in the world (overworld SavedData). Bounded by the number of ships the player builds; records
 * are only removed when a ship is scrapped. Ships in transit are indexed so travel ticking touches only them.
 */
public final class SpacecraftRegistry extends SavedData {

    private static final String NAME = "starbound_frontier_spacecraft";

    private final Map<UUID, SpacecraftRecord> ships = new HashMap<>();
    private final Map<Integer, UUID> byInterior = new HashMap<>();
    private final Set<UUID> inTransit = new LinkedHashSet<>();
    private int nextInterior;

    public static SpacecraftRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(SpacecraftRegistry::new, SpacecraftRegistry::load, null), NAME);
    }

    public SpacecraftRecord create(UUID owner, String name, HullType hull, ShipLocation location) {
        SpacecraftRecord record = new SpacecraftRecord(this, UUID.randomUUID(), owner, name, hull, location);
        if (hull.interior().isPresent()) {
            int index = nextInterior++;
            record.assignInterior(index);
            byInterior.put(index, record.id());
        }
        ships.put(record.id(), record);
        setDirty();
        return record;
    }

    /** Interior plot index the next crewed ship would receive. */
    public int nextInteriorIndex() {
        return nextInterior;
    }

    @Nullable
    public SpacecraftRecord get(UUID id) {
        return ships.get(id);
    }

    @Nullable
    public SpacecraftRecord byInterior(int index) {
        UUID id = byInterior.get(index);
        return id == null ? null : ships.get(id);
    }

    public Collection<SpacecraftRecord> all() {
        return Collections.unmodifiableCollection(ships.values());
    }

    public Collection<SpacecraftRecord> ownedBy(UUID owner) {
        return ships.values().stream().filter(r -> r.owner().equals(owner)).collect(Collectors.toList());
    }

    /** Snapshot of ships currently travelling (safe to iterate while they arrive). */
    public Collection<SpacecraftRecord> inTransit() {
        return inTransit.stream().map(ships::get).filter(r -> r != null).toList();
    }

    void transitChanged(SpacecraftRecord record) {
        if (record.transit() != null) inTransit.add(record.id());
        else inTransit.remove(record.id());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (SpacecraftRecord r : ships.values()) list.add(r.save(registries));
        tag.put("Ships", list);
        tag.putInt("NextInterior", nextInterior);
        tag.putInt("Version", 1);
        return tag;
    }

    public static SpacecraftRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        SpacecraftRegistry registry = new SpacecraftRegistry();
        registry.nextInterior = tag.getInt("NextInterior");
        for (Tag raw : tag.getList("Ships", Tag.TAG_COMPOUND)) {
            SpacecraftRecord r = SpacecraftRecord.load(registry, (CompoundTag) raw, registries);
            registry.ships.put(r.id(), r);
            if (r.interiorIndex() >= 0) registry.byInterior.put(r.interiorIndex(), r.id());
            if (r.transit() != null) registry.inTransit.add(r.id());
            registry.nextInterior = Math.max(registry.nextInterior, r.interiorIndex() + 1);
        }
        return registry;
    }
}

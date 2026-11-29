package com.starboundfrontier.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * The player's knowledge of fuel stockpiles across the universe.
 * <p>
 * Every Fuel Depot reports its stock here while its chunk is loaded. When the player is elsewhere the entry keeps the
 * <em>last known</em> amount; nothing is simulated while unloaded. Navigation uses it to show refuelling
 * opportunities and to decide whether a return trip is feasible with known supplies. The data is bounded by the
 * number of depots the player has built.
 */
public final class FuelDepotRegistry extends SavedData {

    private static final String NAME = "starbound_frontier_fuel_depots";

    public record Entry(long fuelMb, ResourceLocation fluid) {}

    public record Supply(int depots, long fuelMb) {
        public static final Supply NONE = new Supply(0, 0);
    }

    private final Map<GlobalPos, Entry> depots = new HashMap<>();

    public static FuelDepotRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(FuelDepotRegistry::new, FuelDepotRegistry::load, null), NAME);
    }

    public void report(ServerLevel level, BlockPos pos, long fuelMb, ResourceLocation fluid) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        Entry previous = depots.get(key);
        Entry next = new Entry(fuelMb, fluid);
        if (!next.equals(previous)) {
            depots.put(key, next);
            setDirty();
        }
    }

    public void remove(ServerLevel level, BlockPos pos) {
        if (depots.remove(GlobalPos.of(level.dimension(), pos.immutable())) != null) setDirty();
    }

    public Supply supplyIn(ResourceKey<Level> dimension) {
        int count = 0;
        long total = 0;
        for (var e : depots.entrySet()) {
            if (!e.getKey().dimension().equals(dimension)) continue;
            count++;
            total += e.getValue().fuelMb();
        }
        return new Supply(count, total);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        depots.forEach((pos, entry) -> {
            CompoundTag t = new CompoundTag();
            t.putString("Dim", pos.dimension().location().toString());
            t.putLong("Pos", pos.pos().asLong());
            t.putLong("Fuel", entry.fuelMb());
            t.putString("Fluid", entry.fluid().toString());
            list.add(t);
        });
        tag.put("Depots", list);
        return tag;
    }

    private static FuelDepotRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        FuelDepotRegistry registry = new FuelDepotRegistry();
        for (Tag raw : tag.getList("Depots", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            ResourceLocation fluid = ResourceLocation.tryParse(t.getString("Fluid"));
            if (dim == null || fluid == null) continue;
            registry.depots.put(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(t.getLong("Pos"))),
                new Entry(t.getLong("Fuel"), fluid));
        }
        return registry;
    }
}

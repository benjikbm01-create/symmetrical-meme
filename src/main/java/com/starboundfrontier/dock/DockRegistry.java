package com.starboundfrontier.dock;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every Docking Clamp in the world: where crewed spacecraft can land or dock, known to navigation while unloaded. */
public final class DockRegistry extends SavedData {

    private static final String NAME = "starbound_frontier_docks";

    public record Dock(GlobalPos pos, UUID owner, String name, @Nullable UUID occupant) {}

    private final Map<GlobalPos, Dock> docks = new LinkedHashMap<>();

    public static DockRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(DockRegistry::new, DockRegistry::load, null), NAME);
    }

    public void put(GlobalPos pos, UUID owner, String name) {
        Dock old = docks.get(pos);
        docks.put(pos, new Dock(pos, owner, name, old == null ? null : old.occupant()));
        setDirty();
    }

    public void remove(GlobalPos pos) {
        if (docks.remove(pos) != null) setDirty();
    }

    @Nullable
    public Dock get(GlobalPos pos) {
        return docks.get(pos);
    }

    public void setOccupant(GlobalPos pos, @Nullable UUID ship) {
        Dock d = docks.get(pos);
        if (d == null) return;
        docks.put(pos, new Dock(d.pos(), d.owner(), d.name(), ship));
        setDirty();
    }

    public List<Dock> in(ResourceKey<Level> dimension, UUID owner) {
        List<Dock> result = new ArrayList<>();
        for (Dock d : docks.values()) if (d.pos().dimension().equals(dimension) && d.owner().equals(owner)) result.add(d);
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Dock d : docks.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("Dim", d.pos().dimension().location().toString());
            t.putLong("Pos", d.pos().pos().asLong());
            t.putUUID("Owner", d.owner());
            t.putString("Name", d.name());
            if (d.occupant() != null) t.putUUID("Occupant", d.occupant());
            list.add(t);
        }
        tag.put("Docks", list);
        return tag;
    }

    private static DockRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        DockRegistry r = new DockRegistry();
        for (Tag raw : tag.getList("Docks", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            if (dim == null) continue;
            GlobalPos pos = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(t.getLong("Pos")));
            r.docks.put(pos, new Dock(pos, t.getUUID("Owner"), t.getString("Name"), t.hasUUID("Occupant") ? t.getUUID("Occupant") : null));
        }
        return r;
    }
}

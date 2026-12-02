package com.starhaven.infra;

import com.starhaven.data.DataVersions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stage 6I: the server's register of orbital transportation hubs ({@code starhaven_infra}). The Hub Console block
 * entity is the authority for its own switches and facilities; this register is the copy navigation, the route planner
 * and arriving Odysseys read without loading the station's chunks (its figures are "as last seen", refreshed while the
 * station is loaded). Carries {@link DataVersions} like every store; everything in it is new in Stage 6, so absent
 * data simply means "no hubs yet".
 */
public final class InfraData extends SavedData {

    private static final String NAME = "starhaven_infra";

    /** One registered hub: where its console stands and where a flagship moors beside it. */
    public static final class Hub {
        public final int id;
        public String name;
        public final ResourceKey<Level> dimension;
        public final BlockPos pos;
        public Direction facing;
        /** The station the hub serves (its id in {@code SpaceData}), or -1 (a GameTest site). */
        public int station;
        @Nullable public UUID owner;
        public String ownerName = "";
        /** Open to every Odyssey (true) or only to ships whose owner shares the hub owner's crew. */
        public boolean open = true;
        /** As last seen: fuel in the hub's tanks, air in its oxygen tanks, whether every facility is there. */
        public int fuelSeen, oxygenSeen;
        public boolean recognised;

        public Hub(int id, String name, ResourceKey<Level> dimension, BlockPos pos, Direction facing, int station) {
            this.id = id;
            this.name = name;
            this.dimension = dimension;
            this.pos = pos;
            this.facing = facing;
            this.station = station;
        }

        /** Where a moored Odyssey lies: {@link Hubs#MOOR_DISTANCE} blocks out from the console's front, alongside. */
        public Vec3 mooring() {
            return Hubs.mooringPoint(pos, facing);
        }

        public float mooringYaw() {
            return facing.getClockWise().toYRot();
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("Id", id);
            t.putString("Name", name);
            t.putString("Dimension", dimension.location().toString());
            t.put("Pos", NbtUtils.writeBlockPos(pos));
            t.putString("Facing", facing.getSerializedName());
            t.putInt("Station", station);
            if (owner != null) t.putUUID("Owner", owner);
            t.putString("OwnerName", ownerName);
            t.putBoolean("Open", open);
            t.putInt("FuelSeen", fuelSeen);
            t.putInt("OxygenSeen", oxygenSeen);
            t.putBoolean("Recognised", recognised);
            return t;
        }

        static Hub load(CompoundTag t) {
            Direction f = Direction.byName(t.getString("Facing"));
            Hub h = new Hub(t.getInt("Id"), t.getString("Name"),
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dimension"))),
                NbtUtils.readBlockPos(t, "Pos").orElse(BlockPos.ZERO), f == null || f.getAxis().isVertical() ? Direction.NORTH : f,
                t.getInt("Station"));
            if (t.hasUUID("Owner")) h.owner = t.getUUID("Owner");
            h.ownerName = t.getString("OwnerName");
            h.open = !t.contains("Open") || t.getBoolean("Open");
            h.fuelSeen = t.getInt("FuelSeen");
            h.oxygenSeen = t.getInt("OxygenSeen");
            h.recognised = t.getBoolean("Recognised");
            return h;
        }
    }

    private final Map<Integer, Hub> hubs = new LinkedHashMap<>();
    private int nextHub = 1;

    public static InfraData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(InfraData::new, InfraData::load, null), NAME);
    }

    public Collection<Hub> hubs() {
        return hubs.values();
    }

    @Nullable
    public Hub hub(int id) {
        return hubs.get(id);
    }

    @Nullable
    public Hub hubAt(ResourceKey<Level> dimension, BlockPos pos) {
        for (Hub h : hubs.values()) if (h.dimension.equals(dimension) && h.pos.equals(pos)) return h;
        return null;
    }

    /** The hub registered for a station (one per station). */
    @Nullable
    public Hub hubOfStation(int station) {
        if (station < 0) return null;
        for (Hub h : hubs.values()) if (h.station == station) return h;
        return null;
    }

    public Hub addHub(String name, ResourceKey<Level> dimension, BlockPos pos, Direction facing, int station) {
        Hub h = new Hub(nextHub++, name, dimension, pos.immutable(), facing, station);
        hubs.put(h.id, h);
        setDirty();
        return h;
    }

    public void removeHub(Hub h) {
        if (hubs.remove(h.id) != null) setDirty();
    }

    public void touch() {
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DataVersions.write(tag);
        ListTag list = new ListTag();
        hubs.values().forEach(h -> list.add(h.save()));
        tag.put("Hubs", list);
        tag.putInt("NextHub", nextHub);
        return tag;
    }

    private static InfraData load(CompoundTag tag, HolderLookup.Provider registries) {
        InfraData data = new InfraData();
        for (Tag t : tag.getList("Hubs", Tag.TAG_COMPOUND)) {
            Hub h = Hub.load((CompoundTag) t);
            data.hubs.put(h.id, h);
        }
        data.nextHub = Math.max(1, tag.getInt("NextHub"));
        return data;
    }
}

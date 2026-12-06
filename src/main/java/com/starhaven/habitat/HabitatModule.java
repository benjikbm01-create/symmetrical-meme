package com.starhaven.habitat;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;

/** One placed module: its shape, where it is, which ports are connected, its air and its integrity. */
public final class HabitatModule {

    public final int id;
    public final ModuleType type;
    public final int rotation;
    public final BlockPos min;
    /** Connected module id per port, or -1. */
    final int[] links;
    int oxygen;
    boolean breached;
    /** Airlocks: ticks left until re-pressurised after the outer door closed (0 = pressurised). */
    int cycle;
    /** A station's core deck: cannot be taken down with the builder. */
    public boolean locked;
    /** Specialisations fitted to this module (bit per {@link Plating}). */
    int plating;
    /** Stage 7H: the shape of a hand-built sealed room ({@link ModuleType#SEALED_ROOM}); null for every prefab module. */
    @org.jetbrains.annotations.Nullable RoomShape room;
    /** Links a sealed room can hold (prefab ports it opened, rooms it touches through an open hatch). */
    public static final int ROOM_LINKS = 8;

    /** Habitat specialisations: what a module needs to stand up to a destination. */
    public enum Plating {
        /** Heat/cold: without it, life support works twice as hard on Mercury, Venus, Europa, Titan and Enceladus. */
        INSULATION,
        /** Radiation lining: retired with radiation (DECISIONS 111). Never fitted any more, no effect where it was; the
         *  constant stays because the plating bits are saved by ordinal. */
        RADIATION,
        /** Pressure: without it, a module is crushed on Venus or under Europa's ocean. */
        PRESSURE;

        public int bit() {
            return 1 << ordinal();
        }
    }

    public boolean has(Plating p) {
        return (plating & p.bit()) != 0;
    }

    HabitatModule(int id, ModuleType type, int rotation, BlockPos min) {
        this.id = id;
        this.type = type;
        this.rotation = rotation & 3;
        this.min = min.immutable();
        this.links = new int[type == ModuleType.SEALED_ROOM ? ROOM_LINKS : type.ports.size()];
        Arrays.fill(links, -1);
    }

    /** Stage 7H: the room's shape (sealed rooms only), else null. */
    @org.jetbrains.annotations.Nullable
    public RoomShape room() {
        return room;
    }

    /** Oxygen this module holds when full: the prefab's fixed capacity, or a sealed room's by its volume. */
    public int capacity() {
        return room != null ? room.capacity() : type.airCapacity;
    }

    /** Client-side copy for the builder preview (no oxygen/breach state). */
    public static HabitatModule snapshot(int id, ModuleType type, int rotation, BlockPos min, int[] links) {
        HabitatModule m = new HabitatModule(id, type, rotation, min);
        System.arraycopy(links, 0, m.links, 0, Math.min(links.length, m.links.length));
        return m;
    }

    public int[] links() {
        return links.clone();
    }

    public int sizeX() {
        return room != null ? room.sizeX() : ModuleLayout.sizeX(type, rotation);
    }

    public int sizeZ() {
        return room != null ? room.sizeZ() : ModuleLayout.sizeZ(type, rotation);
    }

    public int sizeY() {
        return room != null ? room.sizeY() : type.height;
    }

    /** Lowest corner of the module's box (a sealed room: of its shell). */
    public BlockPos lo() {
        return room != null ? room.min() : min;
    }

    public BlockPos max() {
        return room != null ? room.max() : min.offset(sizeX() - 1, type.height - 1, sizeZ() - 1);
    }

    public AABB box() {
        BlockPos lo = lo();
        return new AABB(lo.getX(), lo.getY(), lo.getZ(), lo.getX() + sizeX(), lo.getY() + sizeY(), lo.getZ() + sizeZ());
    }

    public boolean contains(BlockPos pos) {
        if (room != null) return room.contains(pos);
        return pos.getX() >= min.getX() && pos.getX() < min.getX() + sizeX()
            && pos.getY() >= min.getY() && pos.getY() < min.getY() + type.height
            && pos.getZ() >= min.getZ() && pos.getZ() < min.getZ() + sizeZ();
    }

    /** Inside the hull (not on it). */
    public boolean interior(BlockPos pos) {
        if (room != null) return room.interior(pos);
        return pos.getX() > min.getX() && pos.getX() < min.getX() + sizeX() - 1
            && pos.getY() > min.getY() && pos.getY() < min.getY() + type.height - 1
            && pos.getZ() > min.getZ() && pos.getZ() < min.getZ() + sizeZ() - 1;
    }

    public boolean[] connectedPorts() {
        boolean[] out = new boolean[links.length];
        for (int i = 0; i < links.length; i++) out[i] = links[i] >= 0;
        return out;
    }

    public int link(int port) {
        return links[port];
    }

    public ModuleLayout.Cell cell(BlockPos world) {
        if (room != null) return room.interior(world) ? ModuleLayout.Cell.AIR : ModuleLayout.Cell.HULL;
        int[] l = ModuleLayout.toLocal(type, rotation, min, world);
        return ModuleLayout.cell(type, l[0], l[1], l[2], connectedPorts());
    }

    public int oxygen() {
        return oxygen;
    }

    public boolean breached() {
        return breached;
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Type", type.id());
        t.putInt("Rot", rotation);
        t.put("Min", NbtUtils.writeBlockPos(min));
        t.putIntArray("Links", links);
        t.putInt("Oxygen", oxygen);
        t.putBoolean("Breached", breached);
        t.putInt("Cycle", cycle);
        t.putBoolean("Locked", locked);
        t.putInt("Plating", plating);
        if (room != null) t.put("Room", room.save());   // Stage 7H
        return t;
    }

    static HabitatModule load(CompoundTag t) {
        BlockPos min = NbtUtils.readBlockPos(t, "Min").orElse(BlockPos.ZERO);
        HabitatModule m = new HabitatModule(t.getInt("Id"), ModuleType.byId(t.getString("Type")), t.getInt("Rot"), min);
        int[] links = t.getIntArray("Links");
        for (int i = 0; i < Math.min(links.length, m.links.length); i++) m.links[i] = links[i];
        m.oxygen = t.getInt("Oxygen");
        m.breached = t.getBoolean("Breached");
        m.cycle = t.getInt("Cycle");
        m.locked = t.getBoolean("Locked");
        m.plating = t.getInt("Plating");
        if (m.type == ModuleType.SEALED_ROOM && t.contains("Room")) m.room = RoomShape.load(t.getCompound("Room"));
        return m;
    }
}

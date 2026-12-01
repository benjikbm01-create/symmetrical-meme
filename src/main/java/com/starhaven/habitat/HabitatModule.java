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

    /** Habitat specialisations: what a module needs to stand up to a destination. */
    public enum Plating {
        /** Heat/cold: without it, life support works twice as hard on Mercury, Venus, Europa, Titan and Enceladus. */
        INSULATION,
        /** Radiation: without it, Jupiter's belts reach the crew even inside (Jupiter orbit, Europa). */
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
        this.links = new int[type.ports.size()];
        Arrays.fill(links, -1);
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
        return ModuleLayout.sizeX(type, rotation);
    }

    public int sizeZ() {
        return ModuleLayout.sizeZ(type, rotation);
    }

    public BlockPos max() {
        return min.offset(sizeX() - 1, type.height - 1, sizeZ() - 1);
    }

    public AABB box() {
        return new AABB(min.getX(), min.getY(), min.getZ(), min.getX() + sizeX(), min.getY() + type.height, min.getZ() + sizeZ());
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= min.getX() && pos.getX() < min.getX() + sizeX()
            && pos.getY() >= min.getY() && pos.getY() < min.getY() + type.height
            && pos.getZ() >= min.getZ() && pos.getZ() < min.getZ() + sizeZ();
    }

    /** Inside the hull (not on it). */
    public boolean interior(BlockPos pos) {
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
        return m;
    }
}

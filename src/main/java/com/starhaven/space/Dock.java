package com.starhaven.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * A docking port anywhere (Earth, the Moon or a station). Spacecraft arrive automatically on the pad in front of it.
 * The block entity of the port is the source of truth for fuel/charging; this record lets navigation list the dock
 * without loading its chunk.
 */
public final class Dock {

    public final int id;
    public String name;
    public final ResourceKey<Level> dimension;
    public final BlockPos pos;
    public final Direction facing;
    /** Station the dock belongs to, or -1 (a dock at a planetary base). */
    public int station;
    /** Fuel stored in connected tanks when last seen (shown in navigation as "fuel depot"). */
    public int fuelSeen;

    public Dock(int id, String name, ResourceKey<Level> dimension, BlockPos pos, Direction facing, int station) {
        this.id = id;
        this.name = name;
        this.dimension = dimension;
        this.pos = pos;
        this.facing = facing;
        this.station = station;
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Name", name);
        t.putString("Dimension", dimension.location().toString());
        t.put("Pos", NbtUtils.writeBlockPos(pos));
        t.putString("Facing", facing.getSerializedName());
        t.putInt("Station", station);
        t.putInt("FuelSeen", fuelSeen);
        return t;
    }

    static Dock load(CompoundTag t) {
        Dock d = new Dock(t.getInt("Id"), t.getString("Name"),
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dimension"))),
            NbtUtils.readBlockPos(t, "Pos").orElse(BlockPos.ZERO),
            Direction.byName(t.getString("Facing")) == null ? Direction.NORTH : Direction.byName(t.getString("Facing")),
            t.getInt("Station"));
        d.fuelSeen = t.getInt("FuelSeen");
        return d;
    }
}

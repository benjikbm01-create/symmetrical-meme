package com.starhaven.space;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

/** A player-built orbital station: its identity and where it is. Its rooms and machines are ordinary world blocks. */
public final class Station {

    public final int id;
    public String name;
    /** Planet id of the orbit it is in ("earth_orbit" or "lunar_orbit"). */
    public final String orbit;
    /** Centre of the foundation deck (its top surface is at centre.y). */
    public final BlockPos centre;
    public final long founded;

    public Station(int id, String name, String orbit, BlockPos centre, long founded) {
        this.id = id;
        this.name = name;
        this.orbit = orbit;
        this.centre = centre;
        this.founded = founded;
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Name", name);
        t.putString("Orbit", orbit);
        t.put("Centre", NbtUtils.writeBlockPos(centre));
        t.putLong("Founded", founded);
        return t;
    }

    static Station load(CompoundTag t) {
        return new Station(t.getInt("Id"), t.getString("Name"), t.getString("Orbit"),
            NbtUtils.readBlockPos(t, "Centre").orElse(BlockPos.ZERO), t.getLong("Founded"));
    }
}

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
    /**
     * Stage 6: the vessel whose hangar bay this port is (its record id), or -1 for an ordinary dock. A bay's place for
     * travel is its vessel's current place, not the interiors dimension it physically sits in.
     */
    public int vessel = -1;
    /** Stage 6: the bay number inside that vessel (1-based; 0 for an ordinary dock). */
    public int bay;

    /** Stage 5 landing pads: who may land here. Docks from before Stage 5 have no owner and are public. */
    public enum Access { PUBLIC, CREW, PRIVATE }

    @org.jetbrains.annotations.Nullable
    public java.util.UUID owner;
    public Access access = Access.PUBLIC;
    public String ownerName = "";

    /**
     * Stage 7K: players who have physically visited this pad and established it as a destination (by the Docking Port
     * screen or by landing on it). Only they get it in Navigation's landing-pad list; its owner always has it.
     */
    public final java.util.Set<java.util.UUID> established = new java.util.HashSet<>();

    /** Whether {@code player} has established this pad (Odyssey hangar bays need no establishing: they are your ship). */
    public boolean establishedFor(java.util.UUID player) {
        return vessel >= 0 || player.equals(owner) || established.contains(player);
    }

    /** Whether {@code player} may see this pad in navigation and land on it. */
    public boolean allows(net.minecraft.server.level.ServerPlayer player) {
        if (vessel >= 0) return com.starhaven.odyssey.Odysseys.mayUseBays(player.server, vessel, player.getUUID());
        if (owner == null || access == Access.PUBLIC || owner.equals(player.getUUID())) return true;
        if (access == Access.CREW) return com.starhaven.crew.Crews.get(player.server).sameCrew(owner, player.getUUID());
        return false;
    }

    /** Whether {@code player} may rename the pad or change who can use it (its owner; anyone for ownerless pads). */
    public boolean manageable(net.minecraft.server.level.ServerPlayer player) {
        return owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2);
    }

    public Dock(int id, String name, ResourceKey<Level> dimension, BlockPos pos, Direction facing, int station) {
        this.id = id;
        this.name = name;
        this.dimension = dimension;
        this.pos = pos;
        this.facing = facing;
        this.station = station;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Name", name);
        t.putString("Dimension", dimension.location().toString());
        t.put("Pos", NbtUtils.writeBlockPos(pos));
        t.putString("Facing", facing.getSerializedName());
        t.putInt("Station", station);
        t.putInt("FuelSeen", fuelSeen);
        if (owner != null) t.putUUID("Owner", owner);
        t.putString("OwnerName", ownerName);
        t.putString("Access", access.name());
        if (!established.isEmpty()) {
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            for (java.util.UUID u : established) list.add(NbtUtils.createUUID(u));
            t.put("Established", list);
        }
        if (vessel >= 0) {
            t.putInt("Vessel", vessel);
            t.putInt("Bay", bay);
        }
        return t;
    }

    public static Dock load(CompoundTag t) {
        Dock d = new Dock(t.getInt("Id"), t.getString("Name"),
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dimension"))),
            NbtUtils.readBlockPos(t, "Pos").orElse(BlockPos.ZERO),
            Direction.byName(t.getString("Facing")) == null ? Direction.NORTH : Direction.byName(t.getString("Facing")),
            t.getInt("Station"));
        d.fuelSeen = t.getInt("FuelSeen");
        if (t.hasUUID("Owner")) d.owner = t.getUUID("Owner");
        d.ownerName = t.getString("OwnerName");
        d.vessel = t.contains("Vessel") ? t.getInt("Vessel") : -1;   // absent before Stage 6: an ordinary dock
        d.bay = t.getInt("Bay");
        for (net.minecraft.nbt.Tag u : t.getList("Established", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {   // absent before 7K
            try {
                d.established.add(NbtUtils.loadUUID(u));
            } catch (IllegalArgumentException e) {
                // a malformed entry from hand-edited data: skip it
            }
        }
        try {
            d.access = t.contains("Access") ? Access.valueOf(t.getString("Access")) : Access.PUBLIC;
        } catch (IllegalArgumentException e) {
            d.access = Access.PUBLIC;
        }
        return d;
    }
}

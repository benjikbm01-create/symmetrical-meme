package com.starhaven.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Stage 7K: a Stage 7C derelict satellite ({@code geology.OrbitalWreck}) that someone has sighted. Wrecks are world
 * generation, so nothing records them until a player comes within sight ({@link com.starhaven.ship.Derelicts}); from
 * then on it is a destination in that orbit for the players who saw it (Navigation, Surface: a short timed hop that
 * keeps station beside it). Stored in {@link SpaceData} (optional data: older worlds simply have none yet).
 */
public final class KnownWreck {

    public final int id;
    public final ResourceKey<Level> dimension;
    /** The salvage barrel at the heart of the wreck. */
    public final BlockPos pos;
    /** Who has sighted it (only they see it in Navigation). */
    public final Set<UUID> seenBy = new HashSet<>();

    public KnownWreck(int id, ResourceKey<Level> dimension, BlockPos pos) {
        this.id = id;
        this.dimension = dimension;
        this.pos = pos.immutable();
    }

    public boolean seenBy(UUID player) {
        return seenBy.contains(player);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Dimension", dimension.location().toString());
        t.put("Pos", NbtUtils.writeBlockPos(pos));
        ListTag list = new ListTag();
        for (UUID u : seenBy) list.add(NbtUtils.createUUID(u));
        t.put("SeenBy", list);
        return t;
    }

    public static KnownWreck load(CompoundTag t) {
        KnownWreck w = new KnownWreck(t.getInt("Id"), ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dimension"))),
            NbtUtils.readBlockPos(t, "Pos").orElse(BlockPos.ZERO));
        for (Tag u : t.getList("SeenBy", Tag.TAG_INT_ARRAY)) {
            try {
                w.seenBy.add(NbtUtils.loadUUID(u));
            } catch (IllegalArgumentException e) {
                // a malformed entry from hand-edited data: skip it
            }
        }
        return w;
    }
}

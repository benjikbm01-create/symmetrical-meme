package com.starhaven.ancient.ruin;

import com.starhaven.data.DataVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which warded rooms of a world's ruins are completed (puzzle solved, guardian defeated), so their ward is lifted for
 * good. One store per dimension ({@code data/starhaven_ruins.dat}), keyed by the ruin's start chunk and the room id.
 * Versioned like every Starhaven store ({@link DataVersions}); new in 0.7 (no older data to migrate).
 */
public final class RuinState extends SavedData {

    public static final String NAME = "starhaven_ruins";

    private final Set<String> completed = new LinkedHashSet<>();

    public static RuinState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RuinState::new, RuinState::load, null), NAME);
    }

    public boolean isComplete(String key) {
        return completed.contains(key);
    }

    /** Marks a room complete; returns false if it already was. */
    public boolean complete(String key) {
        boolean added = completed.add(key);
        if (added) setDirty();
        return added;
    }

    public int completedCount() {
        return completed.size();
    }

    private static RuinState load(CompoundTag tag, HolderLookup.Provider registries) {
        RuinState s = new RuinState();
        ListTag list = tag.getList("completed", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) s.completed.add(list.getString(i));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DataVersions.write(tag);
        ListTag list = new ListTag();
        for (String k : completed) list.add(StringTag.valueOf(k));
        tag.put("completed", list);
        return tag;
    }
}

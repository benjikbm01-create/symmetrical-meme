package com.starhaven.construction;

import com.starhaven.Starhaven;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stage 7H: what a room is for, read from what stands in it (no menus, no room types to pick). A room — a hand-built
 * sealed room or a prefab module — is a {@link Purpose} when it holds the right things; the Habitat Overview shows the
 * checklist. A purpose makes the base better at something (see {@link StationServices}); none is ever required.
 * Rooms aboard a vessel never count: big facilities belong to bases and stations (§73).
 */
public final class RoomPurposes {

    public enum Purpose {
        /** Somewhere to sleep, sit and keep things: a bunk or bed, a seat, a cabinet or locker. */
        LIVING,
        /** A Research Station with a Science Desk, Lab Bench or Telescope beside it. */
        RESEARCH,
        /** A Fabricator or Auto-Fabricator with storage for its parts. */
        WORKSHOP,
        /** Four or more storage blocks. */
        STORAGE,
        /** Four or more Hydroponic Trays (or farmland). */
        GREENHOUSE,
        /** Glass in at least a quarter of the walls (12 blocks at least), or a prefab Observation module. */
        OBSERVATION;

        public String key() {
            return name().toLowerCase();
        }
    }

    public static final TagKey<Block> REST = tag("room/rest"), SEATING = tag("room/seating"), STORAGE = tag("room/storage"),
        RESEARCH_CORE = tag("room/research_core"), RESEARCH_AID = tag("room/research_aid"), WORKSHOP_CORE = tag("room/workshop_core"),
        GROWING = tag("room/growing"), WINDOW = tag("room/window");

    public static final int STORAGE_MIN = 4, GREENHOUSE_MIN = 4, WINDOW_MIN = 12;
    /** How long a survey of a room stays good (ticks): rooms change rarely and every lookup is cheap afterwards. */
    public static final int CACHE_TICKS = 200;

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Starhaven.id(path));
    }

    /** What a room holds, counted, and the purposes that follow. */
    public record Survey(Set<Purpose> purposes, int rest, int seats, int storage, int researchCore, int researchAid, int workshopCore,
                         int growing, int windows, int walls, long time) {
        public boolean is(Purpose p) {
            return purposes.contains(p);
        }
    }

    private static final Map<String, Survey> CACHE = new HashMap<>();

    private RoomPurposes() {}

    /** The room's survey (cached for {@value #CACHE_TICKS} ticks). Only loaded blocks are looked at. */
    public static Survey survey(ServerLevel level, HabitatModule m) {
        String key = level.dimension().location() + "#" + m.id;
        Survey s = CACHE.get(key);
        long now = level.getGameTime();
        if (s != null && now - s.time() < CACHE_TICKS && now >= s.time()) return s;
        s = count(level, m, now);
        if (CACHE.size() > 4096) CACHE.clear();
        CACHE.put(key, s);
        return s;
    }

    /** Forget a room's survey (its contents changed in a way that matters now, e.g. the tests). */
    public static void invalidate() {
        CACHE.clear();
    }

    private static Survey count(ServerLevel level, HabitatModule m, long now) {
        int rest = 0, seats = 0, storage = 0, core = 0, aid = 0, work = 0, grow = 0, windows = 0, walls = 0;
        List<BlockPos> inside = new ArrayList<>();
        List<BlockPos> shell = new ArrayList<>();
        if (m.room() != null) {
            inside.addAll(m.room().airBlocks());
            for (long l : m.room().shell()) shell.add(BlockPos.of(l));
        } else {
            BlockPos lo = m.lo(), hi = m.max();
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
                if (m.interior(p)) inside.add(p.immutable());
                else shell.add(p.immutable());
            }
        }
        for (List<BlockPos> list : List.of(inside, shell)) {
            boolean isShell = list == shell;
            for (BlockPos p : list) {
                if (!level.isLoaded(p)) continue;
                BlockState s = level.getBlockState(p);
                if (s.isAir()) continue;
                if (isShell) {
                    walls++;
                    if (s.is(WINDOW)) windows++;
                }
                if (s.is(REST) && isFoot(s)) rest++;
                if (s.is(SEATING)) seats++;
                if (s.is(STORAGE)) storage++;
                if (s.is(RESEARCH_CORE)) core++;
                if (s.is(RESEARCH_AID)) aid++;
                if (s.is(WORKSHOP_CORE)) work++;
                if (s.is(GROWING)) grow++;
            }
        }
        if (m.room() == null) walls = Math.max(walls, 1);
        EnumSet<Purpose> out = EnumSet.noneOf(Purpose.class);
        if (!Planets.isInterior(level)) {
            if (rest > 0 && seats > 0 && storage > 0) out.add(Purpose.LIVING);
            if (core > 0 && aid > 0) out.add(Purpose.RESEARCH);
            if (work > 0 && storage > 0) out.add(Purpose.WORKSHOP);
            if (storage >= STORAGE_MIN) out.add(Purpose.STORAGE);
            if (grow >= GREENHOUSE_MIN) out.add(Purpose.GREENHOUSE);
            if (m.type == ModuleType.OBSERVATION || windows >= WINDOW_MIN && windows * 4 >= walls) out.add(Purpose.OBSERVATION);
        }
        return new Survey(out, rest, seats, storage, core, aid, work, grow, windows, walls, now);
    }

    /** Beds count once (their foot half). */
    private static boolean isFoot(BlockState s) {
        return !s.hasProperty(net.minecraft.world.level.block.BedBlock.PART)
            || s.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT;
    }

    /** The rooms (hand-built or prefab) a block stands in or is part of. */
    public static List<HabitatModule> roomsAt(ServerLevel level, BlockPos pos) {
        HabitatManager manager = HabitatManager.get(level);
        List<HabitatModule> out = new ArrayList<>(manager.roomsAt(pos));
        HabitatModule prefab = manager.prefabAt(pos);
        if (prefab != null && prefab.type != ModuleType.FOUNDATION) out.add(prefab);
        return out;
    }

    /** Whether a block stands in (or in the wall of) a room with this purpose. */
    public static boolean has(ServerLevel level, BlockPos pos, Purpose purpose) {
        if (Planets.isInterior(level)) return false;
        for (HabitatModule m : roomsAt(level, pos)) if (survey(level, m).is(purpose)) return true;
        return false;
    }
}

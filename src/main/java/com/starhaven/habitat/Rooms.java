package com.starhaven.habitat;

import com.starhaven.Starhaven;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7H: the life of a hand-built sealed room, kept by its Atmosphere Controller. The room is an ordinary habitat
 * module ({@link ModuleType#SEALED_ROOM}) in {@link HabitatManager}, so everything the game already does with habitat
 * air works for it unchanged: Oxygen Distributors fill it, people breathe it, a gap vents it, platings fit to it, the
 * PDA and status displays read it. What is new is only how its shape is known (a flood fill, {@link RoomScan}) and
 * that a gap is not a hull breach: close the gap and the room holds air again (no repair step).
 *
 * <p>A room joins prefab modules whose free port it reaches (the port opens: one habitat, one air) and other rooms
 * it touches through an open hatch, and lets them go again when a wall or a closed hatch separates them.
 */
public final class Rooms {

    private Rooms() {}

    /** What a check found, for the controller's status line and screen. */
    public record Check(RoomScan.Kind kind, int module, int volume, @Nullable BlockPos leak, List<BlockPos> path) {}

    /**
     * Checks the room in front of a controller and brings its module up to date: creates it once the room is first
     * closed, reshapes it (air above the new capacity is lost, as it would be into a vented space), marks it open or
     * closed, and joins or releases neighbours. Nothing changes while part of it is not loaded.
     *
     * @param module the controller's room module id, or -1
     */
    public static Check check(ServerLevel level, BlockPos controller, Direction facing, int module) {
        if (Planets.isInterior(level)) return new Check(RoomScan.Kind.VESSEL, -1, 0, null, List.of());
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule m = module >= 0 ? manager.module(module) : null;
        if (m != null && (m.room == null || !m.room.controller.equals(controller))) m = null;
        RoomScan.Result r = RoomScan.scan(level, controller.relative(facing), m == null ? -1 : m.id, manager);
        switch (r.kind()) {
            case UNLOADED -> {
                return new Check(r.kind(), m == null ? -1 : m.id, m == null ? 0 : m.room.volume(), null, List.of());
            }
            case BLOCKED, TOO_SMALL, OPEN -> {
                if (m != null) {
                    boolean was = m.room.sealed;
                    m.room.sealed = false;
                    m.room.leak = r.leak();
                    m.room.leakPath = r.path();
                    m.room.problem = r.kind() == RoomScan.Kind.OPEN ? null : r.kind().name().toLowerCase();
                    if (was) {
                        manager.setDirty();
                        Starhaven.LOG.info("[room] room {} at {} is open ({}, gap near {})", m.id, controller, r.kind(), r.leak());
                    }
                }
                return new Check(r.kind(), m == null ? -1 : m.id, m == null ? 0 : m.room.volume(), r.leak(), r.path());
            }
            default -> { }
        }
        boolean created = false;
        if (m == null) {
            m = manager.add(ModuleType.SEALED_ROOM, 0, controller);
            m.room = new RoomShape(controller, r.air());
            created = true;
        } else if (m.room.volume() != r.air().size() || !m.room.air().equals(r.air())) {
            m.room.reshape(r.air());
        }
        boolean wasSealed = m.room.sealed;
        m.room.sealed = true;
        m.room.leak = null;
        m.room.leakPath = List.of();
        m.room.problem = null;
        // Venus' air and Europa's ocean crush a room just as they crush a prefab module without Pressure Plating;
        // here it simply cannot hold air until the plating is fitted (nothing to repair afterwards).
        if (!m.has(HabitatModule.Plating.PRESSURE) && crushes(level, m)) {
            m.room.sealed = false;
            m.room.problem = "crushed";
        }
        if (m.oxygen > m.capacity()) m.oxygen = m.capacity();
        joinNeighbours(level, manager, m, r);
        manager.setDirty();
        if (created) Starhaven.LOG.info("[room] room {} sealed at {}: {} blocks of air", m.id, controller, m.room.volume());
        else if (!wasSealed && m.room.sealed) Starhaven.LOG.info("[room] room {} at {} closed again ({} blocks)", m.id, controller, m.room.volume());
        if (m.room.sealed && (created || !wasSealed)) {   // the first hand-built room: an advancement for whoever is near
            for (var p : level.players()) {
                if (p.blockPosition().closerThan(controller, 24)) com.starhaven.advancement.Milestones.award(p, "hand_built_room");
            }
        }
        return new Check(m.room.sealed ? RoomScan.Kind.SEALED : RoomScan.Kind.OPEN, m.id, m.room.volume(), null, List.of());
    }

    private static boolean crushes(ServerLevel level, HabitatModule m) {
        if (level.dimension().equals(Planets.VENUS_KEY)) return true;
        return level.dimension().equals(Planets.EUROPA_KEY) && !level.getFluidState(m.max().above()).isEmpty();
    }

    /** Opens prefab ports the room reaches, joins rooms it touches, and lets go of those it no longer does. */
    private static void joinNeighbours(ServerLevel level, HabitatManager manager, HabitatModule m, RoomScan.Result r) {
        // let go first (frees slots)
        for (int i = 0; i < m.links.length; i++) {
            int id = m.links[i];
            if (id < 0) continue;
            HabitatModule other = manager.module(id);
            if (other == null) {
                m.links[i] = -1;
                continue;
            }
            boolean keep;
            if (other.room != null) {
                keep = r.rooms().contains(other.id);
            } else {
                keep = false;
                for (int[] p : r.ports()) if (p[0] == other.id && other.link(p[1]) == m.id) keep = true;
            }
            if (!keep) {
                manager.unlink(m, other);
                if (other.room == null) recap(level, manager, other);
            }
        }
        for (int[] p : r.ports()) {
            HabitatModule prefab = manager.module(p[0]);
            if (prefab == null || prefab.room != null || prefab.link(p[1]) == m.id || prefab.link(p[1]) >= 0) continue;
            int slot = freeSlot(m);
            if (slot < 0) break;
            manager.link(prefab, p[1], m, slot);
            recap(level, manager, prefab);   // the port opens into the room
            Starhaven.LOG.info("[room] room {} joined {} module {} through its port {}", m.id, prefab.type.id(), prefab.id, p[1]);
        }
        for (int id : r.rooms()) {
            HabitatModule other = manager.module(id);
            if (other == null || other.room == null || linked(m, other)) continue;
            int a = freeSlot(m), b = freeSlot(other);
            if (a < 0 || b < 0) continue;
            manager.link(m, a, other, b);
        }
    }

    private static boolean linked(HabitatModule a, HabitatModule b) {
        for (int l : a.links) if (l == b.id) return true;
        return false;
    }

    private static int freeSlot(HabitatModule m) {
        for (int i = 0; i < m.links.length; i++) if (m.links[i] < 0) return i;
        return -1;
    }

    /** Re-places a prefab module's blocks after one of its ports opened or closed. */
    private static void recap(ServerLevel level, HabitatManager manager, HabitatModule prefab) {
        manager.editing = true;
        try {
            HabitatBuilder.place(level, prefab);
        } finally {
            manager.editing = false;
        }
    }

    /** The controller was removed: the room is forgotten (its air with it) and every port it opened closes again. */
    public static void forget(ServerLevel level, int module) {
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule m = manager.module(module);
        if (m == null || m.room == null) return;
        List<HabitatModule> prefabs = new ArrayList<>();
        for (int id : m.links) {
            HabitatModule other = id >= 0 ? manager.module(id) : null;
            if (other != null && other.room == null) prefabs.add(other);
        }
        manager.remove(m);
        for (HabitatModule p : prefabs) recap(level, manager, p);
        Starhaven.LOG.info("[room] room {} at {} forgotten (controller removed)", m.id, m.room.controller);
    }

    /** The room a controller keeps, or null. */
    @Nullable
    public static HabitatModule of(ServerLevel level, int module, BlockPos controller) {
        HabitatModule m = module >= 0 ? HabitatManager.get(level).module(module) : null;
        return m != null && m.room != null && m.room.controller.equals(controller) ? m : null;
    }
}

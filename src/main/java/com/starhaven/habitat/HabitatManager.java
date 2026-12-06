package com.starhaven.habitat;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every habitat module of one dimension, saved with the world. A habitat is a set of modules joined through their
 * ports. It is breathable when no module is breached, no airlock is open on both sides, and its air holds oxygen. Air
 * (O₂ units, one per second per person) only gets in through an Oxygen Distributor on an oxygen network; a new module
 * is a vacuum. Each module's air capacity follows its volume; people breathing, airlock cycles, open airlocks and
 * breaches use or lose it. Ticks once a second, and only modules in loaded chunks take part (no flood fills).
 */
public final class HabitatManager extends SavedData {

    private static final String NAME = "starhaven_habitats";

    /**
     * PRESSURISED = breathable (at least {@link #breathablePercent()} of the habitat's air capacity); FULL = 95 % or
     * more. Below the threshold a sealed habitat is PRESSURISING (a distributor fed it in the last two seconds) or
     * THIN_AIR (not breathable, nothing coming in); NO_OXYGEN = sealed but empty. Ids are appended, never reordered.
     */
    public enum Status { PRESSURISED, NO_OXYGEN, BREACH, VENTING, AIRLOCK_OPEN, CYCLING, PRESSURISING, THIN_AIR, FULL,
        /** Stage 7H: a hand-built room that is not closed (a gap, an open hatch, a broken wall) or cannot hold air. */
        UNSEALED }

    /** Whether people can breathe in a habitat with this status. */
    public static boolean breathable(Status s) {
        return s == Status.PRESSURISED || s == Status.FULL;
    }

    /** Air a habitat needs before it is breathable, as a percentage of its capacity (server config). */
    public static int breathablePercent() {
        return com.starhaven.config.StarhavenConfig.HABITAT_BREATHABLE_PERCENT.get();
    }

    /** Game time each module's habitat last received oxygen (in memory only: "is air coming in right now"). */
    private final java.util.Map<Integer, Long> fedAt = new java.util.HashMap<>();
    /** The level's game time at the last tick (stamps {@link #fedAt}). */
    private long clock;

    /** Airlock door positions in local coordinates (lower halves). */
    static final int[] AIRLOCK_OUTER = {2, 1, 4};
    static final int[] AIRLOCK_INNER = {2, 1, 0};
    /** Re-pressurising an airlock takes this long and this much oxygen. */
    public static final int CYCLE_TICKS = 60;
    public static final int CYCLE_OXYGEN = 50;
    /** Oxygen a person breathes from the habitat per second. */
    public static final int BREATH_PER_SECOND = 1;

    private final Map<Integer, HabitatModule> modules = new LinkedHashMap<>();
    private int nextId = 1;
    /** Suppresses breach detection while the builder edits blocks. */
    boolean editing;

    public static HabitatManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(HabitatManager::new, HabitatManager::load, null), NAME);
    }

    // ------------------------------------------------------------------ queries

    /** One position per connected habitat (its first module), for maps and compasses. */
    public java.util.List<BlockPos> habitatCentres() {
        java.util.Set<HabitatModule> seen = new java.util.HashSet<>();
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (HabitatModule m : modules()) {
            if (seen.contains(m)) continue;
            seen.addAll(habitat(m));
            out.add(m.min);
        }
        return out;
    }

    public Collection<HabitatModule> modules() {
        return modules.values();
    }

    @Nullable
    public HabitatModule module(int id) {
        return modules.get(id);
    }

    /** The module whose box contains {@code pos} (hull included); a prefab module before a sealed room's shell. */
    @Nullable
    public HabitatModule moduleAt(BlockPos pos) {
        HabitatModule room = null;
        for (HabitatModule m : modules.values()) {
            if (!m.contains(pos)) continue;
            if (m.room == null) return m;
            if (room == null) room = m;
        }
        return room;
    }

    /** The prefab (builder-placed) module whose box contains {@code pos}, ignoring hand-built rooms. */
    @Nullable
    public HabitatModule prefabAt(BlockPos pos) {
        for (HabitatModule m : modules.values()) if (m.room == null && m.contains(pos)) return m;
        return null;
    }

    /** Stage 7H: the hand-built rooms whose shell or air includes {@code pos}. */
    public List<HabitatModule> roomsAt(BlockPos pos) {
        List<HabitatModule> out = new ArrayList<>();
        for (HabitatModule m : modules.values()) if (m.room != null && m.room.contains(pos)) out.add(m);
        return out;
    }

    @Nullable
    public HabitatModule interiorAt(BlockPos pos) {
        for (HabitatModule m : modules.values()) if (m.interior(pos)) return m;
        return null;
    }

    /** All modules connected to {@code start}. */
    public List<HabitatModule> habitat(HabitatModule start) {
        List<HabitatModule> out = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<HabitatModule> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.id);
        while (!queue.isEmpty()) {
            HabitatModule m = queue.poll();
            out.add(m);
            for (int link : m.links) {
                HabitatModule n = link >= 0 ? modules.get(link) : null;
                if (n != null && seen.add(n.id)) queue.add(n);
            }
        }
        return out;
    }

    public int oxygen(List<HabitatModule> habitat) {
        int sum = 0;
        for (HabitatModule m : habitat) sum += m.oxygen;
        return sum;
    }

    public int airCapacity(List<HabitatModule> habitat) {
        int sum = 0;
        for (HabitatModule m : habitat) sum += m.capacity();
        return sum;
    }

    public Status status(ServerLevel level, HabitatModule module) {
        List<HabitatModule> habitat = habitat(module);
        for (HabitatModule m : habitat) if (m.breached) return Status.BREACH;
        for (HabitatModule m : habitat) if (m.room != null && !m.room.sealed) return Status.UNSEALED;
        for (HabitatModule m : habitat) {
            if (m.type == ModuleType.AIRLOCK && doorOpen(level, m, AIRLOCK_OUTER) && doorOpen(level, m, AIRLOCK_INNER)) return Status.VENTING;
        }
        if (module.type == ModuleType.AIRLOCK) {
            if (doorOpen(level, module, AIRLOCK_OUTER)) return Status.AIRLOCK_OPEN;
            if (module.cycle > 0) return Status.CYCLING;
        }
        int air = oxygen(habitat), capacity = Math.max(1, airCapacity(habitat));
        if (air <= 0) return Status.NO_OXYGEN;
        if (air * 100L < (long) capacity * breathablePercent()) {
            Long fed = fedAt.get(module.id);
            return fed != null && clock - fed <= 40 ? Status.PRESSURISING : Status.THIN_AIR;
        }
        return air * 100L >= capacity * 95L ? Status.FULL : Status.PRESSURISED;
    }

    public boolean isBreathable(ServerLevel level, BlockPos pos) {
        HabitatModule m = interiorAt(pos);
        return m != null && breathable(status(level, m));
    }

    static boolean doorOpen(ServerLevel level, HabitatModule airlock, int[] local) {
        BlockPos pos = ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, local[0], local[1], local[2]);
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.is(ModBlocks.AIRLOCK_DOOR) && state.getValue(DoorBlock.OPEN);
    }

    // ------------------------------------------------------------------ oxygen

    /** Adds oxygen to the habitat containing {@code pos}; returns what was accepted (0 outside a habitat). */
    public int addOxygen(BlockPos pos, int amount) {
        HabitatModule start = interiorAt(pos);
        if (start == null) return 0;
        return addOxygen(habitat(start), amount);
    }

    /** Adds oxygen to a habitat's modules (fullest first is irrelevant: modules share one air); returns what was accepted. */
    public int addOxygen(List<HabitatModule> habitat, int amount) {
        int left = amount;
        for (HabitatModule m : habitat) {
            int add = Math.min(left, m.capacity() - m.oxygen);
            if (add > 0) {
                m.oxygen += add;
                left -= add;
            }
            if (left <= 0) break;
        }
        if (left != amount) {
            setDirty();
            for (HabitatModule m : habitat) fedAt.put(m.id, clock);
        }
        return amount - left;
    }

    private int takeOxygen(List<HabitatModule> habitat, int amount) {
        int left = amount;
        for (HabitatModule m : habitat) {
            int take = Math.min(left, m.oxygen);
            m.oxygen -= take;
            left -= take;
            if (left <= 0) break;
        }
        if (left != amount) setDirty();
        return amount - left;
    }

    /** Fits a specialisation to a module; returns false if it already has it. */
    public boolean fit(HabitatModule m, HabitatModule.Plating p) {
        if (m.has(p)) return false;
        m.plating |= p.bit();
        setDirty();
        return true;
    }

    /** True if every module of the habitat has the plating. */
    public static boolean allHave(List<HabitatModule> habitat, HabitatModule.Plating p) {
        for (HabitatModule m : habitat) if (!m.has(p)) return false;
        return true;
    }

    // ------------------------------------------------------------------ events

    /** A hull block disappeared without the builder: the module is breached until repaired. */
    public void onHullRemoved(BlockPos pos) {
        if (editing) return;
        HabitatModule m = prefabAt(pos);
        if (m == null || m.breached) return;
        ModuleLayout.Cell expected = m.cell(pos);
        if (expected == ModuleLayout.Cell.AIR) return;
        m.breached = true;
        setDirty();
        Starhaven.LOG.info("[habitat] module {} breached at {}", m.id, pos);
    }

    /** An airlock door moved. Opening the outer door vents the airlock at once (however quickly it is shut again). */
    public void onDoorChanged(ServerLevel level, BlockPos pos) {
        HabitatModule m = moduleAt(pos);
        if (m == null || m.type != ModuleType.AIRLOCK) return;
        if (doorOpen(level, m, AIRLOCK_OUTER)) {
            m.oxygen = 0;
            m.cycle = CYCLE_TICKS;
        }
        setDirty();
    }

    // ------------------------------------------------------------------ ticking

    public void tick(ServerLevel level) {
        clock = level.getGameTime();
        if (modules.isEmpty()) return;
        Set<Integer> done = new HashSet<>();
        for (HabitatModule start : List.copyOf(modules.values())) {
            if (done.contains(start.id) || !level.isLoaded(start.min)) continue;
            List<HabitatModule> habitat = habitat(start);
            for (HabitatModule m : habitat) done.add(m.id);
            tickHabitat(level, habitat);
        }
    }

    private void tickHabitat(ServerLevel level, List<HabitatModule> habitat) {
        boolean leaking = false;
        for (HabitatModule m : habitat) {
            if (m.breached || m.room != null && !m.room.sealed) leaking = true;
            if (m.type != ModuleType.AIRLOCK) continue;
            boolean outer = doorOpen(level, m, AIRLOCK_OUTER);
            boolean inner = doorOpen(level, m, AIRLOCK_INNER);
            if (outer && inner) leaking = true;
            if (outer) {
                if (m.oxygen > 0 || m.cycle == 0) setDirty();
                m.oxygen = 0;
                m.cycle = CYCLE_TICKS;
            } else if (m.cycle > 0) {
                m.cycle = Math.max(0, m.cycle - 20);
                if (m.cycle == 0) {
                    takeOxygen(habitat, CYCLE_OXYGEN);
                    drain(level, m);   // underwater: the cycle pumps the flood water out before letting air in
                    BlockPos door = ModuleLayout.toWorld(m.type, m.rotation, m.min, 2, 1, 2);
                    level.playSound(null, door, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.6f);
                    for (ServerPlayer p : playersIn(level, List.of(m))) {
                        p.displayClientMessage(Component.translatable("message.starhaven.airlock_ready").withStyle(ChatFormatting.AQUA), true);
                    }
                }
                setDirty();
            }
        }
        if (leaking) {
            int total = oxygen(habitat);
            if (total > 0) {
                takeOxygen(habitat, Math.max(50, total / 4));
                Component why = Component.translatable("message.starhaven.habitat_venting");
                for (HabitatModule m : habitat) {   // Stage 7H: a hand-built room says where the air goes
                    if (m.room != null && !m.room.sealed && m.room.leak != null) {
                        BlockPos l = m.room.leak;
                        why = Component.translatable("message.starhaven.room_leaking", l.getX(), l.getY(), l.getZ());
                        break;
                    }
                }
                for (ServerPlayer p : playersIn(level, habitat)) {
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1, 0.5f);
                    p.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
                }
            }
            return;
        }
        crush(level, habitat);
        List<ServerPlayer> breathing = playersIn(level, habitat);
        if (!breathing.isEmpty()) {
            // On scorching or frozen worlds an uninsulated habitat's life support works twice as hard.
            var planet = com.starhaven.world.Planets.of(level.dimension()).orElse(null);
            boolean extreme = planet != null && (planet.has(com.starhaven.world.Planet.Hazard.HEAT) || planet.has(com.starhaven.world.Planet.Hazard.COLD));
            int factor = extreme && !allHave(habitat, HabitatModule.Plating.INSULATION) ? 2 : 1;
            takeOxygen(habitat, breathing.size() * BREATH_PER_SECOND * factor);
        }
    }

    /** Pumps any water out of a module's interior (an airlock that was opened under the ocean). */
    private void drain(ServerLevel level, HabitatModule m) {
        BlockPos lo = m.lo(), hi = m.max();
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
            if (!m.interior(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty() && s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** People breathing a habitat's air right now. */
    public int occupants(ServerLevel level, List<HabitatModule> habitat) {
        return playersIn(level, habitat).size();
    }

    /**
     * Venus' atmosphere and Europa's ocean crush a module without Pressure Plating: it is breached (a slow leak the
     * player can see and fix by plating and repairing). Checked every 10 s for modules in loaded chunks.
     */
    private void crush(ServerLevel level, List<HabitatModule> habitat) {
        if (level.getGameTime() % 200 != 0) return;
        boolean venus = level.dimension().equals(com.starhaven.world.Planets.VENUS_KEY);
        boolean europa = level.dimension().equals(com.starhaven.world.Planets.EUROPA_KEY);
        if (!venus && !europa) return;
        for (HabitatModule m : habitat) {
            if (m.breached || m.room != null || m.has(HabitatModule.Plating.PRESSURE)) continue;   // rooms: see Rooms.check
            boolean underwater = europa && !level.getFluidState(m.max().above()).isEmpty();
            if (!venus && !underwater) continue;
            m.breached = true;
            setDirty();
            for (ServerPlayer p : playersIn(level, habitat)) {
                p.displayClientMessage(Component.translatable("message.starhaven.habitat_crushed").withStyle(ChatFormatting.RED), false);
            }
            Starhaven.LOG.info("[habitat] module {} crushed (no pressure plating) at {}", m.id, m.min);
        }
    }

    private List<ServerPlayer> playersIn(ServerLevel level, List<HabitatModule> habitat) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            BlockPos eye = BlockPos.containing(p.getEyePosition());
            for (HabitatModule m : habitat) {
                if (m.interior(eye)) {
                    out.add(p);
                    break;
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ editing (used by HabitatBuilder)

    HabitatModule add(ModuleType type, int rotation, BlockPos min) {
        HabitatModule m = new HabitatModule(nextId++, type, rotation, min);
        modules.put(m.id, m);
        setDirty();
        return m;
    }

    void remove(HabitatModule m) {
        modules.remove(m.id);
        for (HabitatModule other : modules.values()) {
            for (int i = 0; i < other.links.length; i++) if (other.links[i] == m.id) other.links[i] = -1;
        }
        setDirty();
    }

    void link(HabitatModule a, int portA, HabitatModule b, int portB) {
        a.links[portA] = b.id;
        b.links[portB] = a.id;
        setDirty();
    }

    /** Stage 7H: frees one link slot pair (a room let go of a port or of another room). */
    void unlink(HabitatModule a, HabitatModule b) {
        for (int i = 0; i < a.links.length; i++) if (a.links[i] == b.id) a.links[i] = -1;
        for (int i = 0; i < b.links.length; i++) if (b.links[i] == a.id) b.links[i] = -1;
        setDirty();
    }

    void repaired(HabitatModule m) {
        m.breached = false;
        setDirty();
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (HabitatModule m : modules.values()) list.add(m.save());
        tag.put("Modules", list);
        tag.putInt("NextId", nextId);
        com.starhaven.data.DataVersions.write(tag);
        return tag;
    }

    /** Reads a saved habitat store exactly as loading a world does (the tests' save/load round trips). */
    public static HabitatManager fromTag(CompoundTag tag, HolderLookup.Provider registries) {
        return load(tag, registries);
    }

    private static HabitatManager load(CompoundTag tag, HolderLookup.Provider registries) {
        HabitatManager manager = new HabitatManager();
        manager.nextId = Math.max(1, tag.getInt("NextId"));
        int version = com.starhaven.data.DataVersions.read(tag);
        int air = 0;
        for (Tag t : tag.getList("Modules", Tag.TAG_COMPOUND)) {
            HabitatModule m = HabitatModule.load((CompoundTag) t);
            if (m.type == ModuleType.SEALED_ROOM && m.room == null) {   // Stage 7H: a room without its shape cannot be kept
                Starhaven.LOG.warn("[habitat] hand-built room {} has no saved shape; its controller will measure it again", m.id);
                continue;
            }
            manager.modules.put(m.id, m);
            manager.nextId = Math.max(manager.nextId, m.id + 1);
            air += m.oxygen;
        }
        if (version < com.starhaven.data.DataVersions.FINITE_OXYGEN && !manager.modules.isEmpty()) {
            // Habitat air was already counted in O₂ units: it is kept as it is (a pressurised base stays pressurised).
            com.starhaven.data.DataVersions.log("habitats", version, manager.modules.size() + " modules, " + air + " O2 of air kept;"
                + " from now on air only comes through Oxygen Distributors");
            manager.setDirty();
        }
        return manager;
    }
}

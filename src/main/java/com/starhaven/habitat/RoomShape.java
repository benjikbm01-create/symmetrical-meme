package com.starhaven.habitat;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7H: the shape of a hand-built sealed room — every block of air inside it (from {@link RoomScan}'s flood fill)
 * and the blocks that close it (its shell, derived from the air). Saved with the room's {@link HabitatModule} so a
 * room is breathable from the first tick after a restart; the controller re-checks it while its chunk is loaded.
 * What the last check found (sealed or not, where the gap is, what kind of room it is) is kept in memory only.
 */
public final class RoomShape {

    /** O₂ a room holds per block of air (a prefab Room: 196 blocks of air, 2,000 O₂). */
    public static final int AIR_PER_BLOCK = 10;
    /** The biggest room one controller can keep (blocks of air) and how far it may reach from the controller. */
    public static final int MAX_VOLUME = 2048, MAX_SPAN = 40;
    /** The smallest room worth sealing (blocks of air). */
    public static final int MIN_VOLUME = 2;

    private final LongOpenHashSet interior;
    private final LongOpenHashSet shell = new LongOpenHashSet();
    private BlockPos min = BlockPos.ZERO, max = BlockPos.ZERO;
    /** The Atmosphere Controller that keeps this room. */
    public final BlockPos controller;

    // ---- what the last check found (memory only)
    /** False while the room is open to the outside (a gap, an open hatch, a broken wall): it leaks like a breach. */
    boolean sealed = true;
    /** Where the air escapes, if it does (null when sealed or unknown). */
    @Nullable BlockPos leak;
    /** The flood fill's way out through the gap, for the particle trail. */
    List<BlockPos> leakPath = List.of();
    /** Why it cannot hold air although it is closed (e.g. "crushed": Venus without Pressure Plating), or null. */
    @Nullable String problem;

    RoomShape(BlockPos controller, LongOpenHashSet interior) {
        this.controller = controller.immutable();
        this.interior = interior;
        rebuild();
    }

    /** Recomputes the shell and the bounding box from the air. */
    private void rebuild() {
        shell.clear();
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (long l : interior) {
            p.set(l);
            for (Direction d : Direction.values()) {
                long n = BlockPos.offset(l, d);
                if (!interior.contains(n)) shell.add(n);
            }
            x0 = Math.min(x0, p.getX()); y0 = Math.min(y0, p.getY()); z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX()); y1 = Math.max(y1, p.getY()); z1 = Math.max(z1, p.getZ());
        }
        if (interior.isEmpty()) {
            min = max = controller;
        } else {
            min = new BlockPos(x0 - 1, y0 - 1, z0 - 1);
            max = new BlockPos(x1 + 1, y1 + 1, z1 + 1);
        }
    }

    /** Replaces the air (a new check found the room changed shape). */
    void reshape(LongOpenHashSet air) {
        interior.clear();
        interior.addAll(air);
        rebuild();
    }

    public int volume() {
        return interior.size();
    }

    public int capacity() {
        return interior.size() * AIR_PER_BLOCK;
    }

    public boolean sealed() {
        return sealed;
    }

    @Nullable
    public BlockPos leak() {
        return leak;
    }

    public List<BlockPos> leakPath() {
        return leakPath;
    }

    @Nullable
    public String problem() {
        return problem;
    }

    public boolean interior(BlockPos pos) {
        return interior.contains(pos.asLong());
    }

    /** Air or shell. */
    public boolean contains(BlockPos pos) {
        long l = pos.asLong();
        return interior.contains(l) || shell.contains(l);
    }

    public boolean onShell(BlockPos pos) {
        return shell.contains(pos.asLong());
    }

    public LongSet air() {
        return interior;
    }

    public LongSet shell() {
        return shell;
    }

    public BlockPos min() {
        return min;
    }

    public BlockPos max() {
        return max;
    }

    public int sizeX() {
        return max.getX() - min.getX() + 1;
    }

    public int sizeY() {
        return max.getY() - min.getY() + 1;
    }

    public int sizeZ() {
        return max.getZ() - min.getZ() + 1;
    }

    /** Every block of air, as positions (for scans of what the room holds). */
    public List<BlockPos> airBlocks() {
        List<BlockPos> out = new ArrayList<>(interior.size());
        for (long l : interior) out.add(BlockPos.of(l));
        return out;
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.put("Controller", NbtUtils.writeBlockPos(controller));
        t.putLongArray("Air", interior.toLongArray());
        if (!sealed) t.putBoolean("Open", true);
        return t;
    }

    static RoomShape load(CompoundTag t) {
        BlockPos c = NbtUtils.readBlockPos(t, "Controller").orElse(BlockPos.ZERO);
        RoomShape r = new RoomShape(c, new LongOpenHashSet(t.getLongArray("Air")));
        r.sealed = !t.getBoolean("Open");
        return r;
    }
}

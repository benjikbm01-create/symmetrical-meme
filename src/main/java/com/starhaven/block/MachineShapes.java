package com.starhaven.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Collision and selection shapes of the Stage 7 shaped machines ({@link MachineShapeData}, generated with their
 * models): boxes drawn for the north-facing block, turned for each facing once and cached. Unknown keys give a full
 * block, so a machine without generated data behaves exactly as before.
 */
public final class MachineShapes {

    private static final Map<String, EnumMap<Direction, VoxelShape>> CACHE = new HashMap<>();

    private MachineShapes() {}

    /** The shape for {@code key} (see {@link MachineShapeData}) turned to {@code facing}; a full block if unknown. */
    public static VoxelShape get(String key, Direction facing) {
        EnumMap<Direction, VoxelShape> byFacing;
        synchronized (CACHE) {
            byFacing = CACHE.computeIfAbsent(key, MachineShapes::build);
        }
        if (byFacing == null) return Shapes.block();
        VoxelShape s = byFacing.get(facing.getAxis().isHorizontal() ? facing : Direction.NORTH);
        return s == null ? Shapes.block() : s;
    }

    public static boolean known(String key) {
        return MachineShapeData.BOXES.containsKey(key) || AutomationShapeData.BOXES.containsKey(key)
            || HabitatShapeData.BOXES.containsKey(key);
    }

    private static EnumMap<Direction, VoxelShape> build(String key) {
        double[][] boxes = MachineShapeData.BOXES.get(key);
        if (boxes == null) boxes = AutomationShapeData.BOXES.get(key);   // Stage 7G machines (generate_automation_models.py)
        if (boxes == null) boxes = HabitatShapeData.BOXES.get(key);      // Stage 7H (generate_stage7_habitats.py)
        if (boxes == null) return null;
        EnumMap<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape s = Shapes.empty();
            for (double[] b : boxes) s = Shapes.or(s, rotated(b, d));
            out.put(d, s.optimize());
        }
        return out;
    }

    /** One north-facing box (px) turned about the block's vertical centre line to face {@code d}. */
    static VoxelShape rotated(double[] b, Direction d) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        double ax0, az0, ax1, az1;
        switch (d) {
            case EAST -> { ax0 = 16 - z1; ax1 = 16 - z0; az0 = x0; az1 = x1; }
            case SOUTH -> { ax0 = 16 - x1; ax1 = 16 - x0; az0 = 16 - z1; az1 = 16 - z0; }
            case WEST -> { ax0 = z0; ax1 = z1; az0 = 16 - x1; az1 = 16 - x0; }
            default -> { ax0 = x0; ax1 = x1; az0 = z0; az1 = z1; }
        }
        return Block.box(clamp(ax0), clamp(b[1]), clamp(az0), clamp(ax1), clamp(b[4]), clamp(az1));
    }

    /** A point given in north-facing model pixels, turned to {@code d}, in block units (0..1) — for particles. */
    public static double[] localToWorld(Direction d, double x, double y, double z) {
        double wx, wz;
        switch (d) {
            case EAST -> { wx = 16 - z; wz = x; }
            case SOUTH -> { wx = 16 - x; wz = 16 - z; }
            case WEST -> { wx = z; wz = 16 - x; }
            default -> { wx = x; wz = z; }
        }
        return new double[]{wx / 16, y / 16, wz / 16};
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(16, v));
    }
}

package com.starhaven.automation;

import com.starhaven.block.AutomationShapeData;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Collision boxes of the Stage 7G machines that face all six ways (generated with their models). */
public final class AutomationShapes {

    public static final double[][] TRANSFER_NODE = AutomationShapeData.BOXES.get("transfer_node");

    private AutomationShapes() {}

    /** One north-facing box (px) turned to face {@code d} (up/down turn about the x axis, as in the blockstate). */
    public static VoxelShape box(double[] b, Direction d) {
        double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        double[] r = switch (d) {
            case EAST -> new double[]{16 - z1, y0, x0, 16 - z0, y1, x1};
            case SOUTH -> new double[]{16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0};
            case WEST -> new double[]{z0, y0, 16 - x1, z1, y1, 16 - x0};
            case UP -> new double[]{x0, 16 - z1, y0, x1, 16 - z0, y1};
            case DOWN -> new double[]{x0, z0, 16 - y1, x1, z1, 16 - y0};
            default -> new double[]{x0, y0, z0, x1, y1, z1};
        };
        return Block.box(c(r[0]), c(r[1]), c(r[2]), c(r[3]), c(r[4]), c(r[5]));
    }

    private static double c(double v) {
        return Math.max(0, Math.min(16, v));
    }
}

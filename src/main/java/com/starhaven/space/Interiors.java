package com.starhaven.space;

import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Wayfarer's walkable interior: an 11 × 7 × 23 cabin built once in the vessel's cell of the interiors dimension.
 * From the nose: bridge with panoramic windows and the helm, living quarters (bunks, table), cargo and workshop
 * (lockers, a fabricator), engineering (the engineering console), and the airlock hatch on the port side. Walls are
 * permanent; everything inside can be rearranged and decorated with ordinary blocks.
 */
public final class Interiors {

    public static final int W = 11, H = 7, L = 23;

    private Interiors() {}

    public static void ensure(ServerLevel level, VesselRecord v) {
        if (v.interiorBuilt) return;
        build(level, v);
        v.interiorBuilt = true;
        SpaceData.get(level.getServer()).touch();
    }

    private static void build(ServerLevel level, VesselRecord v) {
        BlockPos o = v.cellOrigin();
        for (int cx = o.getX() >> 4; cx <= (o.getX() + W) >> 4; cx++) for (int cz = 0; cz <= (L >> 4) + 1; cz++) level.getChunk(cx, cz);
        BlockState hull = ModBlocks.VESSEL_HULL.defaultBlockState();
        BlockState floor = ModBlocks.VESSEL_FLOOR.defaultBlockState();
        BlockState glass = ModBlocks.VESSEL_WINDOW.defaultBlockState();
        BlockState light = ModBlocks.VESSEL_LIGHT.defaultBlockState();
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < L; z++) {
            boolean wall = x == 0 || x == W - 1 || z == 0 || z == L - 1;
            BlockState s;
            if (y == 0) s = floor;
            else if (y == H - 1) s = (x == 5 && z % 4 == 2) ? light : hull;
            else if (!wall) s = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            else if (z == 0 && x >= 2 && x <= 8 && y >= 2 && y <= 4) s = glass;                        // bridge panorama
            else if ((x == 0 || x == W - 1) && y == 3 && (z == 2 || z == 3 || z == 7 || z == 8 || z == 15 || z == 16)) s = glass;
            else s = hull;
            level.setBlock(o.offset(x, y, z), s, Block.UPDATE_CLIENTS);
        }
        // Bridge
        place(level, o.offset(5, 1, 2), ModBlocks.HELM_CONSOLE, Direction.SOUTH);
        place(level, o.offset(3, 1, 3), ModBlocks.CHAIR, Direction.NORTH);
        place(level, o.offset(7, 1, 3), ModBlocks.CHAIR, Direction.NORTH);
        // Living quarters
        place(level, o.offset(1, 1, 7), ModBlocks.BUNK, Direction.EAST);
        place(level, o.offset(1, 1, 9), ModBlocks.BUNK, Direction.EAST);
        level.setBlock(o.offset(5, 1, 8), ModBlocks.TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        place(level, o.offset(4, 1, 8), ModBlocks.CHAIR, Direction.EAST);
        place(level, o.offset(6, 1, 8), ModBlocks.CHAIR, Direction.WEST);
        place(level, o.offset(1, 3, 8), ModBlocks.WALL_LAMP, Direction.EAST);
        // Cargo and workshop
        for (int z = 13; z <= 15; z++) place(level, o.offset(1, 1, z), ModBlocks.LOCKER, Direction.EAST);
        place(level, o.offset(9, 1, 14), ModBlocks.FABRICATOR, Direction.WEST);
        place(level, o.offset(9, 3, 13), ModBlocks.STATUS_DISPLAY, Direction.WEST);
        // Engineering
        place(level, o.offset(5, 1, 20), ModBlocks.ENGINEERING_CONSOLE, Direction.NORTH);
        place(level, o.offset(1, 3, 19), ModBlocks.WALL_LAMP, Direction.EAST);
        place(level, o.offset(9, 3, 19), ModBlocks.WALL_LAMP, Direction.WEST);
        // Airlock hatch, port side
        place(level, o.offset(W - 1, 1, 11), ModBlocks.VESSEL_HATCH, Direction.WEST);
        place(level, o.offset(W - 1, 2, 11), ModBlocks.VESSEL_HATCH, Direction.WEST);
    }

    private static void place(ServerLevel level, BlockPos pos, Block block, Direction facing) {
        BlockState s = block.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) s = s.setValue(HorizontalDirectionalBlock.FACING, facing);
        else if (s.hasProperty(MachineBlock.FACING)) s = s.setValue(MachineBlock.FACING, facing);
        level.setBlock(pos, s, Block.UPDATE_ALL);
    }
}

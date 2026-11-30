package com.starboundfrontier.interior;

import com.starboundfrontier.registry.SBBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Builds a spacecraft interior into its plot the first time anyone boards. Hand-laid layouts, no structure files. */
public final class InteriorBuilder {

    private InteriorBuilder() {}

    public static void build(ServerLevel level, BlockPos origin, InteriorLayout layout) {
        shell(level, origin, layout);
        if (layout == InteriorLayout.FREIGHTER) freighter(level, origin);
        else shuttle(level, origin);
    }

    private static void shell(ServerLevel level, BlockPos o, InteriorLayout l) {
        BlockState wall = SBBlocks.HULL_PLATING.defaultBlockState();
        BlockState deck = SBBlocks.DECK_PLATING.defaultBlockState();
        for (int x = 0; x < l.width(); x++) {
            for (int y = 0; y < l.height(); y++) {
                for (int z = 0; z < l.length(); z++) {
                    boolean edge = x == 0 || x == l.width() - 1 || z == 0 || z == l.length() - 1;
                    BlockState state = y == 0 || y == l.height() - 1 ? deck : edge ? wall : Blocks.AIR.defaultBlockState();
                    level.setBlock(o.offset(x, y, z), state, 2);
                }
            }
        }
        // Forward canopy and side portholes
        for (int x = 1; x < l.width() - 1; x++) {
            for (int y = 2; y < l.height() - 1; y++) level.setBlock(o.offset(x, y, 0), SBBlocks.HULL_WINDOW.defaultBlockState(), 2);
        }
        for (int z = 3; z < l.length() - 3; z += 4) {
            level.setBlock(o.offset(0, 2, z), SBBlocks.HULL_WINDOW.defaultBlockState(), 2);
            level.setBlock(o.offset(l.width() - 1, 2, z), SBBlocks.HULL_WINDOW.defaultBlockState(), 2);
        }
        // Ceiling lights
        for (int z = 2; z < l.length() - 1; z += 3) level.setBlock(o.offset(l.width() / 2, l.height() - 1, z), SBBlocks.HULL_LIGHT.defaultBlockState(), 2);
        // Airlock in the aft wall (two-high hatch)
        int cx = l.width() / 2;
        BlockState hatch = SBBlocks.AIRLOCK_HATCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        level.setBlock(o.offset(cx, 1, l.length() - 1), hatch, 2);
        level.setBlock(o.offset(cx, 2, l.length() - 1), hatch, 2);
    }

    private static BlockState facing(net.minecraft.world.level.block.Block block, Direction d) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d);
    }

    private static void bed(ServerLevel level, BlockPos head, Direction toHead) {
        BlockState bed = Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.FACING, toHead);
        level.setBlock(head.relative(toHead.getOpposite()), bed.setValue(BedBlock.PART, BedPart.FOOT), 2);
        level.setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD), 2);
    }

    private static void shuttle(ServerLevel level, BlockPos o) {
        // Cockpit: navigation console facing aft, pilot's step
        level.setBlock(o.offset(3, 1, 1), facing(SBBlocks.NAVIGATION_CONSOLE, Direction.SOUTH), 2);
        level.setBlock(o.offset(2, 1, 1), Blocks.LIGHT_GRAY_CARPET.defaultBlockState(), 2);
        level.setBlock(o.offset(4, 1, 1), Blocks.LIGHT_GRAY_CARPET.defaultBlockState(), 2);
        // Bunks
        bed(level, o.offset(1, 1, 4), Direction.NORTH);
        bed(level, o.offset(5, 1, 4), Direction.NORTH);
        // Galley / workshop: crafting table and the equipment locker
        level.setBlock(o.offset(5, 1, 6), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(o.offset(1, 1, 6), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST), 2);
        // Engineering: ship systems terminal and life support
        level.setBlock(o.offset(5, 1, 8), facing(SBBlocks.SHIP_TERMINAL, Direction.WEST), 2);
        level.setBlock(o.offset(5, 2, 8), SBBlocks.LIFE_SUPPORT_UNIT.defaultBlockState(), 2);
        // Cargo access
        level.setBlock(o.offset(1, 1, 8), facing(SBBlocks.SHIP_TERMINAL, Direction.EAST), 2);
        level.setBlock(o.offset(1, 1, 9), Blocks.IRON_TRAPDOOR.defaultBlockState(), 2);
    }

    private static void freighter(ServerLevel level, BlockPos o) {
        level.setBlock(o.offset(4, 1, 1), facing(SBBlocks.NAVIGATION_CONSOLE, Direction.SOUTH), 2);
        for (int x : new int[]{2, 3, 5, 6}) level.setBlock(o.offset(x, 1, 1), Blocks.LIGHT_GRAY_CARPET.defaultBlockState(), 2);
        bed(level, o.offset(1, 1, 4), Direction.NORTH);
        bed(level, o.offset(7, 1, 4), Direction.NORTH);
        level.setBlock(o.offset(7, 1, 6), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(o.offset(1, 1, 6), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST), 2);
        level.setBlock(o.offset(7, 1, 8), facing(SBBlocks.SHIP_TERMINAL, Direction.WEST), 2);
        level.setBlock(o.offset(7, 2, 8), SBBlocks.LIFE_SUPPORT_UNIT.defaultBlockState(), 2);
        // Cargo bay: two hold terminals, hazard-marked deck
        level.setBlock(o.offset(1, 1, 11), facing(SBBlocks.SHIP_TERMINAL, Direction.EAST), 2);
        level.setBlock(o.offset(7, 1, 12), facing(SBBlocks.SHIP_TERMINAL, Direction.WEST), 2);
        for (int x = 2; x <= 6; x++) {
            level.setBlock(o.offset(x, 0, 10), SBBlocks.HULL_PLATING.defaultBlockState(), 2);
            level.setBlock(o.offset(x, 0, 14), SBBlocks.HULL_PLATING.defaultBlockState(), 2);
        }
    }
}

package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import com.starhaven.elysian.ElysianFeatures;
import com.starhaven.halcyon.HalcyonFeatures;
import com.starhaven.nyx.NyxFeatures;
import com.starhaven.wildlife.AlienFlora.Liking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Stage 7F blocks (ids are a contract): the Galley and the six alien tree saplings. Each sapling grows the tree its world
 * generates ({@link AlienSapling}); where it comes from: the tree's leaves (or cap) drop it now and then, like vanilla.
 */
public final class WildBlocks {

    private static BlockBehaviour.Properties sapling(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)
            .pushReaction(PushReaction.DESTROY);
    }

    public static final Block GALLEY = register("galley", new GalleyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
        .strength(2.0f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(s -> s.getValue(GalleyBlock.LIT) ? 6 : 0)));

    /** Viridia's parasol tree (sporewood stem under a parasol cap). */
    public static final Block PARASOL_SPROUT = register("parasol_sprout", new AlienSapling(sapling(MapColor.COLOR_CYAN), Liking.ANY, 8, 2,
        (level, pos, r, s) -> {
            HalcyonFeatures.parasolTree(level, pos, r, 0.75);
            return true;
        }));

    /** Zephyria's plume tree (cloudwood under pink plumes): wants open sky. */
    public static final Block CLOUDWOOD_SAPLING = register("cloudwood_sapling", new AlienSapling(sapling(MapColor.COLOR_PINK), Liking.SUN, 8, 2,
        (level, pos, r, s) -> {
            ElysianFeatures.plumeTree(level, pos, r, 0.8);
            return true;
        }));

    /** Aurora's glowwood: one sapling grows a small duskbloom-crowned tree, four in a square a giant glowwood. */
    public static final Block GLOWWOOD_SAPLING = register("glowwood_sapling", new AlienSapling(sapling(MapColor.COLOR_LIGHT_BLUE)
        .lightLevel(s -> 3), Liking.ANY, 7, 2, WildBlocks::growGlowwood));

    /** Pelagia's spiral palm: wants open sky. */
    public static final Block SPIRALPALM_SPROUT = register("spiralpalm_sprout", new AlienSapling(sapling(MapColor.COLOR_GREEN), Liking.SUN, 9, 2,
        (level, pos, r, s) -> {
            ElysianFeatures.spiralPalm(level, pos, r);
            return true;
        }));

    /** Noctis' gloomwood: a shade-lover, it grows only out of bright light. */
    public static final Block GLOOMWOOD_SAPLING = register("gloomwood_sapling", new AlienSapling(sapling(MapColor.COLOR_BLACK)
        .lightLevel(s -> 2), Liking.SHADE, 9, 2, (level, pos, r, s) -> {
            NyxFeatures.gloomwood(level, pos, r);
            return true;
        }));

    /** Noctis' giant lumicap from a spore: in the dark, like a vanilla mushroom. */
    public static final Block LUMICAP_SPORE = register("lumicap_spore", new AlienSapling(sapling(MapColor.COLOR_CYAN)
        .lightLevel(s -> 5), Liking.SHADE, 6, 2, (level, pos, r, s) -> {
            NyxFeatures.lumicap(level, pos, r, 0.8);
            return true;
        }));

    private WildBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    /** A 2×2 square of glowwood saplings that includes {@code pos}: its north-west corner, or null. */
    static BlockPos square(net.minecraft.server.level.ServerLevel level, BlockPos pos, Block sapling) {
        for (int ox = -1; ox <= 0; ox++) for (int oz = -1; oz <= 0; oz++) {
            BlockPos c = pos.offset(ox, 0, oz);
            boolean all = true;
            for (int dx = 0; dx <= 1 && all; dx++) for (int dz = 0; dz <= 1 && all; dz++) {
                BlockPos p = c.offset(dx, 0, dz);
                if (!p.equals(pos) && !level.getBlockState(p).is(sapling)) all = false;
            }
            if (all) return c;
        }
        return null;
    }

    private static boolean growGlowwood(net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource r, AlienSapling s) {
        BlockPos corner = square(level, pos, s);
        if (corner != null) {
            for (BlockPos p : BlockPos.betweenClosed(corner.offset(-1, 1, -1), corner.offset(2, 24, 2))) {
                var st = level.getBlockState(p);
                if (!(st.isAir() || st.canBeReplaced() || st.is(net.minecraft.tags.BlockTags.LEAVES))) return false;
            }
            for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) level.setBlock(corner.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 2);
            ElysianFeatures.giantGlowwood(level, corner, r);
            if (level.getBlockState(corner).isAir()) {   // nothing grew: put the saplings back
                for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) level.setBlock(corner.offset(dx, 0, dz), s.defaultBlockState(), 2);
                return false;
            }
            return true;
        }
        ElysianFeatures.duskbloom(level, pos, r);
        return true;
    }
}

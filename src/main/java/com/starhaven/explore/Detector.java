package com.starhaven.explore;

import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModSounds;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Finding resources nearby without revealing a whole planet: a limited radius, the nearest match only, and only
 * loaded chunks. Chunk sections whose palette cannot contain the target are skipped, so a scan stays cheap.
 */
public final class Detector {

    private Detector() {}

    /** What a detector can be tuned to, per place (the first entry is the default). */
    public static List<Block> targets(ServerLevel level) {
        List<Block> out = new ArrayList<>();
        if (Planets.isMars(level)) {
            out.add(ModBlocks.HEMATITE_ORE);
            out.add(ModBlocks.SUBSURFACE_ICE);
            out.add(ModBlocks.FERRIC_CLAY);
            out.add(ModBlocks.POLAR_ICE);
        } else if (level.dimension().equals(Planets.MOON_KEY)) {
            out.add(ModBlocks.ILMENITE_ORE);
            out.add(ModBlocks.LUNAR_ICE);
            out.add(ModBlocks.ANORTHOSITE);
        } else {
            out.add(Blocks.IRON_ORE);
            out.add(Blocks.COPPER_ORE);
            out.add(Blocks.COAL_ORE);
            out.add(Blocks.GOLD_ORE);
            out.add(Blocks.REDSTONE_ORE);
            out.add(Blocks.DIAMOND_ORE);
        }
        return out;
    }

    public static Predicate<BlockState> matcher(Block target) {
        if (target == Blocks.IRON_ORE) return s -> s.is(Blocks.IRON_ORE) || s.is(Blocks.DEEPSLATE_IRON_ORE);
        if (target == Blocks.COPPER_ORE) return s -> s.is(Blocks.COPPER_ORE) || s.is(Blocks.DEEPSLATE_COPPER_ORE);
        if (target == Blocks.COAL_ORE) return s -> s.is(Blocks.COAL_ORE) || s.is(Blocks.DEEPSLATE_COAL_ORE);
        if (target == Blocks.GOLD_ORE) return s -> s.is(Blocks.GOLD_ORE) || s.is(Blocks.DEEPSLATE_GOLD_ORE);
        if (target == Blocks.REDSTONE_ORE) return s -> s.is(Blocks.REDSTONE_ORE) || s.is(Blocks.DEEPSLATE_REDSTONE_ORE);
        if (target == Blocks.DIAMOND_ORE) return s -> s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE);
        return s -> s.is(target);
    }

    /** Nearest block matching {@code wanted} within {@code range} of {@code center}, or null. */
    public static BlockPos find(ServerLevel level, BlockPos center, int range, Predicate<BlockState> wanted) {
        BlockPos best = null;
        double bestD = (double) range * range;
        int minSx = SectionPos.blockToSectionCoord(center.getX() - range), maxSx = SectionPos.blockToSectionCoord(center.getX() + range);
        int minSz = SectionPos.blockToSectionCoord(center.getZ() - range), maxSz = SectionPos.blockToSectionCoord(center.getZ() + range);
        int minSy = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(center.getY() - range));
        int maxSy = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(center.getY() + range));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int sx = minSx; sx <= maxSx; sx++) {
            for (int sz = minSz; sz <= maxSz; sz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) continue;
                for (int sy = minSy; sy <= maxSy; sy++) {
                    LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(wanted)) continue;
                    for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                        if (!wanted.test(section.getBlockState(x, y, z))) continue;
                        p.set(sx * 16 + x, sy * 16 + y, sz * 16 + z);
                        double d = p.distSqr(center);
                        if (d < bestD) {
                            bestD = d;
                            best = p.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    /** A detector pulse: result to the HUD, a ping that is quicker and higher the closer the find. */
    public static void pulse(ServerPlayer player, Block target, int range) {
        BlockPos at = find(player.serverLevel(), player.blockPosition(), range, matcher(target));
        String id = BuiltInRegistries.BLOCK.getKey(target).toString();
        ModNetwork.sendDetection(player, at == null ? "" : id, at, range);
        float pitch = at == null ? 0.6f : 0.8f + 1.2f * (1 - (float) Math.sqrt(at.distSqr(player.blockPosition())) / range);
        player.playNotifySound(ModSounds.DETECTOR_PING, SoundSource.PLAYERS, 0.7f, pitch);
    }

    /** Rover Scanner Mast: every two seconds, the nearest ore or ice of this place within 32 blocks. */
    public static void mastPing(ServerPlayer driver, VehicleEntity rover) {
        ServerLevel level = driver.serverLevel();
        BlockPos best = null;
        Block found = null;
        for (Block b : targets(level)) {
            BlockPos at = find(level, rover.blockPosition(), 32, matcher(b));
            if (at != null && (best == null || at.distSqr(rover.blockPosition()) < best.distSqr(rover.blockPosition()))) {
                best = at;
                found = b;
            }
        }
        ModNetwork.sendDetection(driver, found == null ? "" : BuiltInRegistries.BLOCK.getKey(found).toString(), best, 32);
    }
}

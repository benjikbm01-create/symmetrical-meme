package com.starhaven.automation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import com.starhaven.data.DataVersions;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Arrays;

/**
 * Where people placed blocks (Stage 7G): every block placed from an item (by a player, or anything else that places a
 * {@link net.minecraft.world.item.BlockItem}) is remembered in its chunk, so the Excavator can tell a stone wall someone
 * built from the stone it grew in. Breaking a block by hand forgets it again. Stored with the chunk (one long per block,
 * versioned); chunks nobody built in carry nothing.
 *
 * <p>Blocks placed before Stage 7G were never recorded; the Excavator's natural-ground tag (no cobblestone, bricks,
 * planks, glass…) and its "never next to a built block or a block entity" rule protect those (docs/STAGE7_AUTOMATION.md).
 */
public final class PlacedBlocks {

    /** The marks of one chunk (block positions as longs). */
    public static final class Marks {
        final LongOpenHashSet positions;

        Marks(LongOpenHashSet positions) {
            this.positions = positions;
        }

        public int size() {
            return positions.size();
        }
    }

    private static final Codec<Marks> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf(DataVersions.KEY, DataVersions.LEGACY).forGetter(m -> DataVersions.CURRENT),
        Codec.LONG_STREAM.fieldOf("Positions").forGetter(m -> Arrays.stream(m.positions.toLongArray()))
    ).apply(i, (version, stream) -> new Marks(new LongOpenHashSet(stream.toArray()))));

    public static final AttachmentType<Marks> MARKS = AttachmentRegistry.<Marks>builder()
        .persistent(CODEC)
        .buildAndRegister(Starhaven.id("placed_blocks"));

    private PlacedBlocks() {}

    static void init() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> unmark(level, pos));
    }

    /** Remembers that a block was placed at {@code pos} (server side). */
    public static void mark(Level level, BlockPos pos) {
        if (level.isClientSide() || !level.isLoaded(pos)) return;
        LevelChunk chunk = level.getChunkAt(pos);
        Marks m = chunk.getAttached(MARKS);
        if (m == null) {
            m = new Marks(new LongOpenHashSet());
            chunk.setAttached(MARKS, m);
        }
        if (m.positions.add(pos.asLong())) chunk.setUnsaved(true);
    }

    /** Forgets a mark (the block is gone). */
    public static void unmark(Level level, BlockPos pos) {
        if (level.isClientSide() || !level.isLoaded(pos)) return;
        LevelChunk chunk = level.getChunkAt(pos);
        Marks m = chunk.getAttached(MARKS);
        if (m != null && m.positions.remove(pos.asLong())) chunk.setUnsaved(true);
    }

    /** True if someone placed the block at {@code pos} (false in chunks that are not loaded). */
    public static boolean isPlaced(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        Marks m = level.getChunkAt(pos).getAttached(MARKS);
        return m != null && m.positions.contains(pos.asLong());
    }
}

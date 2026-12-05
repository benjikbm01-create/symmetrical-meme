package com.starhaven.ancient.ruin;

import com.starhaven.ancient.AncientSounds;
import com.starhaven.guide.Hints;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 7E wards: an ancient ruin's puzzle rooms and guardian arenas (and a shell of rock round them) cannot be mined,
 * built in, blown up or pushed by pistons until the room is completed — its mechanism solved, its guardian defeated.
 * Only those rooms are warded: never a whole ruin, never the land round it, never a chunk generated before the ruin
 * (a ward is found through the chunk's own structure references, which old chunks do not have). Wards keep the way
 * out open: they only ever stop changes to blocks, never movement, and every warded room has an open way out
 * (GameTest {@code AncientGameTests.wardedRoomsAlwaysHaveAWayOut}). Creative players are not stopped.
 */
public final class Wards {

    /** A room found at a position: the ruin piece it belongs to and the room. */
    public record RoomRef(RuinPiece piece, RuinPlan.Room room) {
        public String key() {
            return Wards.key(room);
        }
    }

    /** Rock around a warded room that is warded too (no tunnelling in beside the walls). */
    public static final int SHELL = 2;

    private static final Map<UUID, Long> LAST_NOTICE = new ConcurrentHashMap<>();

    private Wards() {}

    /** The completion key of a room: its id and the corner of its box (unique within a dimension). */
    public static String key(RuinPlan.Room room) {
        return room.id() + "@" + room.box().minX() + "," + room.box().minY() + "," + room.box().minZ();
    }

    /** The room of a ruin (of the given kind, or any if null) whose box contains the position, inflated by {@code margin}. */
    public static RoomRef roomAt(ServerLevel level, BlockPos pos, RuinPlan.Kind kind, int margin) {
        ChunkAccess chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_REFERENCES, false);
        if (chunk == null) return null;
        Map<Structure, it.unimi.dsi.fastutil.longs.LongSet> refs = chunk.getAllReferences();
        if (refs.isEmpty()) return null;
        RoomRef[] found = new RoomRef[1];
        for (var e : refs.entrySet()) {
            if (!(e.getKey() instanceof RuinStructure)) continue;
            level.structureManager().fillStartsForStructure(e.getKey(), e.getValue(), start -> {
                if (found[0] != null) return;
                for (StructurePiece piece : start.getPieces()) {
                    if (!(piece instanceof RuinPiece rp)) continue;
                    for (RuinPlan.Room r : rp.rooms()) {
                        if (kind != null && r.kind() != kind) continue;
                        if (kind == null && r.kind() == RuinPlan.Kind.GRAVITY) continue;
                        if (r.box().inflatedBy(margin).isInside(pos)) {
                            found[0] = new RoomRef(rp, r);
                            return;
                        }
                    }
                }
            });
            if (found[0] != null) break;
        }
        return found[0];
    }

    /** The active ward over a position (a warded room not yet completed, with its shell), or null. */
    public static RoomRef wardAt(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return null;
        RoomRef ref = roomAt(sl, pos, null, SHELL);
        if (ref == null) return null;
        return RuinState.get(sl).isComplete(ref.key()) ? null : ref;
    }

    public static boolean isWarded(Level level, BlockPos pos) {
        return wardAt(level, pos) != null;
    }

    /** The gravity of an ancient gravity field at a position (orbital ruins), or -1 outside one. */
    public static float gravityAt(ServerLevel level, BlockPos pos) {
        RoomRef ref = roomAt(level, pos, RuinPlan.Kind.GRAVITY, 0);
        return ref == null ? -1 : ref.room().gravity();
    }

    /**
     * Whether a player may change the block at a position; if not, tells them why (once a second) with a shimmer of
     * the ward on the block. Creative players always may.
     */
    public static boolean mayChange(ServerPlayer player, BlockPos pos) {
        if (player.isCreative() || player.isSpectator()) return true;
        RoomRef ref = wardAt(player.level(), pos);
        if (ref == null) return true;
        notice(player, pos, ref);
        return false;
    }

    static void notice(ServerPlayer player, BlockPos pos, RoomRef ref) {
        long now = player.serverLevel().getGameTime();
        Long last = LAST_NOTICE.get(player.getUUID());
        if (last != null && now - last < 20) return;
        LAST_NOTICE.put(player.getUUID(), now);
        String why = ref.room().kind() == RuinPlan.Kind.ARENA ? "arena" : "puzzle";
        player.displayClientMessage(Component.translatable("ward.starhaven." + why).withStyle(ChatFormatting.AQUA), true);
        Hints.show(player, "ancient_ward");
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 14, 0.4, 0.4, 0.4, 0.6);
        level.playSound(null, pos, AncientSounds.WARD, SoundSource.BLOCKS, 0.6f, 1.0f);
    }

    /** Explosions: warded blocks are taken off the list of blocks to destroy. */
    public static void filterExplosion(Level level, java.util.List<BlockPos> toBlow) {
        if (!(level instanceof ServerLevel) || toBlow.isEmpty()) return;
        toBlow.removeIf(p -> isWarded(level, p));
    }

    /**
     * Whether a position lies in an ancient ruin: inside any of its pieces' boxes, inflated by {@code margin} (for
     * automation that must never dig into a ruin, solved or not). Found through the chunk's own structure references,
     * so land generated before the ruins existed is never covered.
     */
    public static boolean inRuin(ServerLevel level, BlockPos pos, int margin) {
        ChunkAccess chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_REFERENCES, false);
        if (chunk == null) return false;
        Map<Structure, it.unimi.dsi.fastutil.longs.LongSet> refs = chunk.getAllReferences();
        if (refs.isEmpty()) return false;
        boolean[] found = new boolean[1];
        for (var e : refs.entrySet()) {
            if (!(e.getKey() instanceof RuinStructure)) continue;
            level.structureManager().fillStartsForStructure(e.getKey(), e.getValue(), start -> {
                if (found[0]) return;
                for (StructurePiece piece : start.getPieces())
                    if (piece instanceof RuinPiece && piece.getBoundingBox().inflatedBy(margin).isInside(pos)) {
                        found[0] = true;
                        return;
                    }
            });
            if (found[0]) return true;
        }
        return false;
    }

    /** For tests: whether a start is one of ours. */
    public static boolean isRuin(StructureStart start) {
        return start.getStructure() instanceof RuinStructure;
    }
}

package com.starhaven.ancient.block;

import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.ancient.ruin.RuinState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * An ancient puzzle mechanism. Three kinds, each solved by observing the room and trying things in it:
 * <ul>
 *   <li>{@code dials} — glyph dials must show the glyphs the room shows elsewhere (numbered by carved marks);</li>
 *   <li>{@code sequence} — the floor tiles light in an order (with a tone each) while someone is in the room and idle;
 *       walking the tiles in the same order solves it, a wrong tile resets it;</li>
 *   <li>{@code power} — dead sockets must each get an ancient power cell (found in the ruin).</li>
 * </ul>
 * Solving lights the room's lamps and conduits, lifts the ward on the room for good ({@link RuinState}) and opens the
 * seals, ring by ring. Nothing here is random at play time: the solution is fixed by the ruin's plan.
 */
public final class MechanismBlockEntity extends BlockEntity implements RuinPlan.Configurable {

    /** Ticks a tile stays lit while the sequence is shown, and between two tiles. */
    public static final int SHOW_LIT = 10, SHOW_STEP = 16, IDLE_BEFORE_SHOW = 100;

    private String kind = "dials";
    private String room = "";
    private BoundingBox roomBox;
    private final List<BlockPos> parts = new ArrayList<>();
    private int[] targets = new int[0];
    private int[] sequence = new int[0];
    private final List<BlockPos> seals = new ArrayList<>();
    private final List<BlockPos> lights = new ArrayList<>();
    private boolean solved;
    private int opening = -1;
    // sequence state (not saved: a reload simply shows the sequence again)
    private int showing = -1, showTick, input, idle;
    private long lastStepTick;
    private BlockPos lastStep;

    public MechanismBlockEntity(BlockPos pos, BlockState state) {
        super(AncientContent.MECHANISM_BE, pos, state);
    }

    public boolean solved() {
        return solved;
    }

    public String kind() {
        return kind;
    }

    public List<BlockPos> parts() {
        return parts;
    }

    public List<BlockPos> seals() {
        return seals;
    }

    public int[] targets() {
        return targets;
    }

    public int[] sequence() {
        return sequence;
    }

    public String roomKey() {
        return room;
    }

    public boolean showing() {
        return showing >= 0;
    }

    // ------------------------------------------------------------------ configuration and saving

    @Override
    public void configure(CompoundTag tag) {
        loadConfig(tag);
        setChanged();
    }

    private void loadConfig(CompoundTag tag) {
        kind = tag.getString("kind");
        room = tag.getString("room");
        if (tag.contains("box")) {
            int[] b = tag.getIntArray("box");
            roomBox = new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]);
        }
        read(tag, "parts", parts);
        read(tag, "seals", seals);
        read(tag, "lights", lights);
        targets = tag.getIntArray("targets");
        sequence = tag.getIntArray("sequence");
    }

    private static void read(CompoundTag tag, String key, List<BlockPos> out) {
        out.clear();
        if (tag.contains(key, Tag.TAG_LONG_ARRAY)) for (long l : tag.getLongArray(key)) out.add(BlockPos.of(l));
    }

    private static LongArrayTag write(List<BlockPos> list) {
        return new LongArrayTag(list.stream().mapToLong(BlockPos::asLong).toArray());
    }

    /** The configuration of a mechanism (designs build it with this). */
    public static CompoundTag config(String kind, String room, BoundingBox box, List<BlockPos> parts, int[] targets, int[] sequence,
                                     List<BlockPos> seals, List<BlockPos> lights) {
        CompoundTag t = new CompoundTag();
        t.putString("kind", kind);
        t.putString("room", room);
        if (box != null) t.putIntArray("box", new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
        t.put("parts", write(parts));
        t.put("seals", write(seals));
        t.put("lights", write(lights));
        t.putIntArray("targets", targets);
        t.putIntArray("sequence", sequence);
        return t;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        CompoundTag c = config(kind, room, roomBox, parts, targets, sequence, seals, lights);
        tag.merge(c);
        tag.putBoolean("solved", solved);
        tag.putInt("opening", opening);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadConfig(tag);
        solved = tag.getBoolean("solved");
        opening = tag.contains("opening") ? tag.getInt("opening") : -1;
    }

    // ------------------------------------------------------------------ finding the mechanism of a part

    /** The mechanism that lists this part, within the part's chunk and the chunks round it (or null). */
    public static MechanismBlockEntity find(ServerLevel level, BlockPos part) {
        int cx = part.getX() >> 4, cz = part.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (!level.hasChunk(cx + dx, cz + dz)) continue;
                LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof MechanismBlockEntity m && m.parts.contains(part)) return m;
                }
            }
        return null;
    }

    // ------------------------------------------------------------------ play

    public static void tick(Level level, BlockPos pos, BlockState state, MechanismBlockEntity m) {
        ServerLevel sl = (ServerLevel) level;
        if (m.opening >= 0) m.open(sl);
        if (m.solved || !m.kind.equals("sequence") || m.sequence.length == 0) return;
        if (m.showing >= 0) {
            m.show(sl);
            return;
        }
        m.idle++;
        if (m.idle >= IDLE_BEFORE_SHOW && sl.getGameTime() % 10 == 0 && m.someoneInRoom(sl)) m.startShow();
    }

    private void startShow() {
        showing = 0;
        showTick = 0;
        input = 0;
        idle = 0;
    }

    private void show(ServerLevel level) {
        int step = showTick / SHOW_STEP, within = showTick % SHOW_STEP;
        if (step >= sequence.length) {
            showing = -1;
            idle = 0;
            return;
        }
        BlockPos tile = tileFor(sequence[step]);
        if (tile != null && within == 0) {
            setLit(level, tile, true);
            level.playSound(null, tile, AncientSounds.TONES[sequence[step] & 3], SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (tile != null && within == SHOW_LIT) setLit(level, tile, false);
        showTick++;
    }

    private BlockPos tileFor(int glyph) {
        for (BlockPos p : parts) {
            BlockState s = level == null ? null : level.getBlockState(p);
            if (s != null && s.is(AncientBlocks.SEQUENCE_TILE) && s.getValue(PuzzleBlocks.Tile.GLYPH) == glyph) return p;
        }
        return null;
    }

    private static void setLit(ServerLevel level, BlockPos p, boolean lit) {
        BlockState s = level.getBlockState(p);
        if (s.is(AncientBlocks.SEQUENCE_TILE) && s.getValue(PuzzleBlocks.Tile.LIT) != lit) level.setBlock(p, s.setValue(PuzzleBlocks.Tile.LIT, lit), Block.UPDATE_CLIENTS);
    }

    private boolean someoneInRoom(ServerLevel level) {
        AABB box = roomBox != null ? AABB.of(roomBox).inflate(1) : new AABB(worldPosition).inflate(10);
        return !level.getEntitiesOfClass(Player.class, box, p -> !p.isSpectator() && p.isAlive()).isEmpty();
    }

    /** A footstep on a sequence tile. */
    public void stepped(ServerLevel level, BlockPos tile, ServerPlayer player) {
        if (solved || !kind.equals("sequence") || sequence.length == 0) return;
        long now = level.getGameTime();
        boolean fresh = !tile.equals(lastStep) || now - lastStepTick > 10;
        lastStepTick = now;
        lastStep = tile;
        if (!fresh || showing >= 0) return;
        idle = 0;
        int glyph = level.getBlockState(tile).getValue(PuzzleBlocks.Tile.GLYPH);
        if (glyph == sequence[input]) {
            level.playSound(null, tile, AncientSounds.TONES[glyph & 3], SoundSource.BLOCKS, 1.0f, 1.0f);
            setLit(level, tile, true);
            level.scheduleTick(tile, AncientBlocks.SEQUENCE_TILE, 8);
            input++;
            if (input >= sequence.length) solve(level, player);
        } else {
            input = 0;
            level.playSound(null, tile, AncientSounds.FAIL, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.sendParticles(ParticleTypes.SMOKE, tile.getX() + 0.5, tile.getY() + 1.05, tile.getZ() + 0.5, 12, 0.3, 0.05, 0.3, 0.01);
            idle = IDLE_BEFORE_SHOW - 40;     // the sequence plays again shortly
        }
    }

    /** A dial turned or a socket charged: is the puzzle solved now? */
    public void partChanged(ServerLevel level, BlockPos part, Player player) {
        if (solved) return;
        boolean ok = !parts.isEmpty();
        for (int i = 0; i < parts.size() && ok; i++) {
            BlockState s = level.getBlockState(parts.get(i));
            if (kind.equals("dials")) ok = s.is(AncientBlocks.GLYPH_DIAL) && i < targets.length && s.getValue(PuzzleBlocks.Dial.SYMBOL) == targets[i];
            else if (kind.equals("power")) ok = s.is(AncientBlocks.POWER_SOCKET) && s.getValue(PuzzleBlocks.Socket.CHARGED);
            else ok = false;
        }
        if (ok) solve(level, player);
        else if (kind.equals("power") && level.getBlockState(part).is(AncientBlocks.POWER_SOCKET)) {
            long charged = parts.stream().filter(p -> level.getBlockState(p).is(AncientBlocks.POWER_SOCKET)
                && level.getBlockState(p).getValue(PuzzleBlocks.Socket.CHARGED)).count();
            player.displayClientMessage(Component.translatable("ancient.starhaven.socket_progress", charged, parts.size())
                .withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** Solves the puzzle (also used by tests): lights, lifts the ward, starts opening the seals. */
    public void solve(ServerLevel level, Player by) {
        if (solved) return;
        solved = true;
        opening = 0;
        level.setBlock(worldPosition, getBlockState().setValue(MechanismBlock.SOLVED, true), Block.UPDATE_ALL);
        if (!room.isEmpty()) RuinState.get(level).complete(room);
        for (BlockPos p : lights) {
            BlockState s = level.getBlockState(p);
            if (s.is(AncientBlocks.ANCIENT_LAMP)) level.setBlock(p, s.setValue(DecorBlocks.Lamp.LIT, true), Block.UPDATE_ALL);
            else if (s.is(AncientBlocks.ANCIENT_CONDUIT)) level.setBlock(p, s.setValue(DecorBlocks.Conduit.POWERED, true), Block.UPDATE_ALL);
        }
        level.playSound(null, worldPosition, AncientSounds.SOLVED, SoundSource.BLOCKS, 1.5f, 1.0f);
        AABB box = roomBox != null ? AABB.of(roomBox).inflate(6) : new AABB(worldPosition).inflate(16);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box, p -> !p.isSpectator())) {
            p.displayClientMessage(Component.translatable("ancient.starhaven.solved").withStyle(ChatFormatting.AQUA), true);
            AncientContent.award(p, "ancient/solve_puzzle");
        }
        seals.sort(Comparator.comparingDouble(p -> p.distSqr(centre(seals))));
        setChanged();
    }

    private static BlockPos centre(List<BlockPos> list) {
        if (list.isEmpty()) return BlockPos.ZERO;
        long x = 0, y = 0, z = 0;
        for (BlockPos p : list) {
            x += p.getX();
            y += p.getY();
            z += p.getZ();
        }
        return new BlockPos((int) (x / list.size()), (int) (y / list.size()), (int) (z / list.size()));
    }

    /** Opens the seals from the middle outward, a ring every 3 ticks (about a second for a door). */
    private void open(ServerLevel level) {
        if (opening == 0 && !seals.isEmpty()) level.playSound(null, centre(seals), AncientSounds.SEAL_OPEN, SoundSource.BLOCKS, 1.6f, 1.0f);
        if (opening % 3 == 0) {
            int per = Math.max(1, seals.size() / 6);
            int from = (opening / 3) * per;
            for (int i = from; i < Math.min(seals.size(), from + per); i++) {
                BlockPos p = seals.get(i);
                openSeal(level, p);
            }
            if (from + per >= seals.size()) {
                opening = -1;
                setChanged();
                return;
            }
        }
        opening++;
    }

    /**
     * Opens one seal block: it vanishes in a shimmer; a ladder below it carries on up through the opening (a seal in a
     * floor over a ladder leaves a climbable way through).
     */
    public static void openSeal(ServerLevel level, BlockPos p) {
        if (!level.getBlockState(p).is(AncientBlocks.ANCIENT_SEAL)) return;
        BlockState below = level.getBlockState(p.below());
        BlockState next = below.is(Blocks.LADDER) ? below : level.getFluidState(p).isEmpty() && isWaterAround(level, p)
            ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        level.setBlock(p, next, Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.8);
        level.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.01);
    }

    /** A sunken seal opens into water, not a bubble of air. */
    private static boolean isWaterAround(ServerLevel level, BlockPos p) {
        int water = 0;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (level.getFluidState(p.relative(d)).is(net.minecraft.tags.FluidTags.WATER)) water++;
        return water >= 2;
    }

    /** A player looks the mechanism over: what it waits for (never the answer); a sequence plays again. */
    public void examine(ServerLevel level, Player player) {
        String what = solved ? "solved_still" : switch (kind) {
            case "sequence" -> "examine_sequence";
            case "power" -> "examine_power";
            default -> "examine_dials";
        };
        player.displayClientMessage(Component.translatable("ancient.starhaven." + what).withStyle(ChatFormatting.AQUA), true);
        if (!solved && kind.equals("sequence") && showing < 0) startShow();
    }
}

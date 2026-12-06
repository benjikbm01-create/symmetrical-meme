package com.starhaven.ancient.block;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.ancient.ruin.RuinState;
import com.starhaven.data.DataVersions;
import com.starhaven.guide.Hints;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The guardian core of an arena. The fight's whole fairness lives here:
 * <ul>
 *   <li><b>waking</b> — when a player (survival or adventure) steps into the arena, the core rumbles for
 *       {@value #AWAKEN_TICKS} ticks, then the guardian rises at its place, scaled for the players in the arena;</li>
 *   <li><b>participants</b> — every player seen in the arena during the fight, dead or alive, connected or not;</li>
 *   <li><b>reset</b> — when no living player has been in the arena for {@value #RESET_TICKS} ticks (everyone died,
 *       left or disconnected), the guardian goes back to rest at full health and the fight starts over next time;
 *       the arena's way out never closes, so nobody is ever shut in;</li>
 *   <li><b>victory</b> — every participant of the winning fight becomes eligible for the arena's reliquary (each
 *       claims once, and one player claiming never takes anything from another), the ward over the arena is lifted
 *       for good and the sealed way to the reliquary opens;</li>
 *   <li><b>rematch</b> — after the guardian has fallen, a player who is not yet eligible can wake it again from the
 *       core, so a later arrival is never locked out of the reward by someone else's victory.</li>
 * </ul>
 * The guardian itself is never saved: if the arena unloads mid-fight, the core wakes up at rest.
 */
public final class GuardianCoreBlockEntity extends BlockEntity implements RuinPlan.Configurable {

    public static final int AWAKEN_TICKS = 60, RESET_TICKS = 200;
    public static final int DORMANT = 0, ACTIVE = 1, DEFEATED = 2;

    private String boss = "";
    private String room = "";
    private BoundingBox arena;
    private BlockPos spawn;
    private BlockPos reliquary;
    private final List<BlockPos> seals = new ArrayList<>();
    private final List<BlockPos> lights = new ArrayList<>();
    private int state = DORMANT;
    private int fightId;
    private int awaken;
    private int empty;
    private int opening = -1;
    private UUID bossUuid;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> eligible = new LinkedHashSet<>();
    private boolean fixState;

    public GuardianCoreBlockEntity(BlockPos pos, BlockState state) {
        super(AncientContent.CORE_BE, pos, state);
    }

    // ------------------------------------------------------------------ queries

    public int state() {
        return state;
    }

    public boolean awakening() {
        return state == ACTIVE && awaken > 0;
    }

    public boolean isEligible(UUID player) {
        return eligible.contains(player);
    }

    public Set<UUID> eligible() {
        return eligible;
    }

    public Set<UUID> participants() {
        return participants;
    }

    public BoundingBox arena() {
        return arena;
    }

    public String roomKey() {
        return room;
    }

    public BlockPos reliquary() {
        return reliquary;
    }

    public List<BlockPos> seals() {
        return seals;
    }

    public String bossId() {
        return boss;
    }

    /** The guardian of the fight under way (or null). */
    public AncientGuardian guardian(ServerLevel level) {
        if (bossUuid == null) return null;
        Entity e = level.getEntity(bossUuid);
        return e instanceof AncientGuardian g ? g : null;
    }

    /** Whether this guardian is the one of the fight under way (anything else is discarded by the guardian itself). */
    public boolean owns(AncientGuardian g) {
        return state == ACTIVE && awaken == 0 && g.getUUID().equals(bossUuid) && g.fightId() == fightId;
    }

    // ------------------------------------------------------------------ configuration and saving

    public static CompoundTag config(String boss, String room, BoundingBox arena, BlockPos spawn, BlockPos reliquary, List<BlockPos> seals,
                                     List<BlockPos> lights) {
        CompoundTag t = new CompoundTag();
        t.putString("boss", boss);
        t.putString("room", room);
        t.putIntArray("arena", new int[]{arena.minX(), arena.minY(), arena.minZ(), arena.maxX(), arena.maxY(), arena.maxZ()});
        t.putLong("spawn", spawn.asLong());
        if (reliquary != null) t.putLong("reliquary", reliquary.asLong());
        t.put("seals", new LongArrayTag(seals.stream().mapToLong(BlockPos::asLong).toArray()));
        t.put("lights", new LongArrayTag(lights.stream().mapToLong(BlockPos::asLong).toArray()));
        return t;
    }

    @Override
    public void configure(CompoundTag tag) {
        loadConfig(tag);
        setChanged();
    }

    private void loadConfig(CompoundTag t) {
        boss = t.getString("boss");
        room = t.getString("room");
        int[] b = t.getIntArray("arena");
        if (b.length == 6) arena = new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]);
        spawn = BlockPos.of(t.getLong("spawn"));
        reliquary = t.contains("reliquary") ? BlockPos.of(t.getLong("reliquary")) : null;
        seals.clear();
        for (long l : t.getLongArray("seals")) seals.add(BlockPos.of(l));
        lights.clear();
        for (long l : t.getLongArray("lights")) lights.add(BlockPos.of(l));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        DataVersions.write(tag);
        tag.merge(config(boss, room, arena == null ? new BoundingBox(worldPosition) : arena, spawn == null ? worldPosition : spawn, reliquary, seals, lights));
        tag.putInt("state", state);
        tag.putInt("fight", fightId);
        tag.putInt("opening", opening);
        ListTag el = new ListTag();
        for (UUID u : eligible) el.add(NbtUtils.createUUID(u));
        tag.put("eligible", el);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadConfig(tag);
        state = tag.getInt("state");
        fightId = tag.getInt("fight");
        opening = tag.contains("opening") ? tag.getInt("opening") : -1;
        eligible.clear();
        ListTag el = tag.getList("eligible", Tag.TAG_INT_ARRAY);
        for (Tag t : el) eligible.add(NbtUtils.loadUUID(t));
        // a fight is never resumed from disk: the guardian was not saved, so the core wakes up at rest
        if (state == ACTIVE) {
            state = DORMANT;
            fixState = true;
        }
    }

    // ------------------------------------------------------------------ the fight

    public static void tick(Level level, BlockPos pos, BlockState bs, GuardianCoreBlockEntity c) {
        ServerLevel sl = (ServerLevel) level;
        if (c.fixState) {
            c.fixState = false;
            c.setBlockState(sl, c.state);
        }
        if (c.arena == null || c.spawn == null) return;
        switch (c.state) {
            case DORMANT -> {
                if (sl.getGameTime() % 10 != 0) return;
                List<Player> in = c.fighters(sl);
                if (!in.isEmpty()) c.beginAwakening(sl, in);
            }
            case ACTIVE -> c.tickFight(sl);
            default -> {
                if (c.opening >= 0) c.open(sl);
            }
        }
    }

    private List<Player> fighters(ServerLevel level) {
        return level.getEntitiesOfClass(Player.class, AABB.of(arena).inflate(0.5), p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
    }

    /** Wakes the guardian for the players in the arena now (tests and the encounter check; play wakes it by presence). */
    public boolean wake(ServerLevel level) {
        List<Player> in = fighters(level);
        if (in.isEmpty() || state == ACTIVE) return false;
        beginAwakening(level, in);
        return true;
    }

    private void beginAwakening(ServerLevel level, List<Player> in) {
        state = ACTIVE;
        awaken = AWAKEN_TICKS;
        empty = 0;
        participants.clear();
        for (Player p : in) participants.add(p.getUUID());
        setBlockState(level, ACTIVE);
        level.playSound(null, spawn, AncientSounds.GUARDIAN_WAKE, SoundSource.HOSTILE, 2.5f, 1.0f);
        for (Player p : in) {
            p.displayClientMessage(Component.translatable("ancient.starhaven.guardian_wakes").withStyle(ChatFormatting.RED), true);
            if (p instanceof ServerPlayer sp) Hints.show(sp, "ancient_guardian");
        }
        setChanged();
    }

    private void tickFight(ServerLevel level) {
        if (awaken > 0) {
            awaken--;
            level.sendParticles(ParticleTypes.ENCHANT, spawn.getX() + 0.5, spawn.getY() + 1.5, spawn.getZ() + 0.5, 6, 1.2, 1.2, 1.2, 1.0);
            if (awaken % 20 == 0) level.sendParticles(ParticleTypes.LARGE_SMOKE, spawn.getX() + 0.5, spawn.getY() + 0.2, spawn.getZ() + 0.5, 10, 1.5, 0.1, 1.5, 0.02);
            if (awaken == 0) spawnGuardian(level);
            return;
        }
        if (level.getGameTime() % 10 != 0) return;
        AncientGuardian g = guardian(level);
        if (g == null || !g.isAlive()) {
            if (state == ACTIVE) reset(level, "lost");
            return;
        }
        List<Player> in = fighters(level);
        for (Player p : in) participants.add(p.getUUID());
        g.scaleFor(in.size());
        empty = in.isEmpty() ? empty + 10 : 0;
        if (empty >= RESET_TICKS) reset(level, "empty");
    }

    private void spawnGuardian(ServerLevel level) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(boss));
        Entity e = type.create(level);
        if (!(e instanceof AncientGuardian g)) {
            Starhaven.LOG.error("[ruins] guardian core at {} names no guardian: {}", worldPosition, boss);
            reset(level, "bad");
            return;
        }
        fightId++;
        g.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
        int players = Math.max(1, fighters(level).size());
        g.bind(worldPosition, arena, spawn, fightId, players);
        level.addFreshEntity(g);
        bossUuid = g.getUUID();
        level.playSound(null, spawn, AncientSounds.GUARDIAN_RISE, SoundSource.HOSTILE, 3.0f, 1.0f);
        setChanged();
    }

    /** Everyone is gone (dead, left, disconnected): the guardian goes back to rest, the fight can start over. */
    public void reset(ServerLevel level, String why) {
        AncientGuardian g = guardian(level);
        if (g != null) g.discard();
        bossUuid = null;
        boolean wasDefeated = !eligible.isEmpty() && RuinState.get(level).isComplete(room);
        state = wasDefeated ? DEFEATED : DORMANT;
        awaken = 0;
        empty = 0;
        participants.clear();
        setBlockState(level, state);
        level.playSound(null, spawn, AncientSounds.GUARDIAN_REST, SoundSource.HOSTILE, 2.0f, 1.0f);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, AABB.of(arena).inflate(24), p -> true)) {
            p.displayClientMessage(Component.translatable("ancient.starhaven.guardian_rests").withStyle(ChatFormatting.GRAY), true);
        }
        Starhaven.LOG.info("[ruins] guardian {} at {} reset ({})", boss, worldPosition, why);
        setChanged();
    }

    /** The guardian has fallen: participants become eligible, the ward lifts, the way to the reward opens. */
    public void guardianDefeated(ServerLevel level, AncientGuardian g) {
        if (state != ACTIVE || !g.getUUID().equals(bossUuid)) return;
        for (Player p : fighters(level)) participants.add(p.getUUID());
        eligible.addAll(participants);
        state = DEFEATED;
        bossUuid = null;
        if (!room.isEmpty()) RuinState.get(level).complete(room);
        setBlockState(level, DEFEATED);
        opening = 0;
        for (BlockPos p : lights) {
            BlockState s = level.getBlockState(p);
            if (s.is(AncientBlocks.ANCIENT_LAMP)) level.setBlock(p, s.setValue(DecorBlocks.Lamp.LIT, true), Block.UPDATE_ALL);
            else if (s.is(AncientBlocks.ANCIENT_CONDUIT)) level.setBlock(p, s.setValue(DecorBlocks.Conduit.POWERED, true), Block.UPDATE_ALL);
        }
        if (reliquary != null) {
            BlockState r = level.getBlockState(reliquary);
            if (r.is(AncientBlocks.ANCIENT_RELIQUARY)) level.setBlock(reliquary, r.setValue(ReliquaryBlock.OPEN, true), Block.UPDATE_ALL);
        }
        level.playSound(null, spawn, AncientSounds.GUARDIAN_FALL, SoundSource.HOSTILE, 3.0f, 1.0f);
        for (UUID u : participants) {
            if (level.getServer().getPlayerList().getPlayer(u) instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("ancient.starhaven.guardian_defeated").withStyle(ChatFormatting.GOLD), true);
                AncientContent.award(p, "ancient/defeat_guardian");
            }
        }
        seals.sort(Comparator.comparingDouble(p -> p.distSqr(worldPosition)));
        participants.clear();
        setChanged();
    }

    private void open(ServerLevel level) {
        if (opening == 0 && !seals.isEmpty()) level.playSound(null, seals.get(0), AncientSounds.SEAL_OPEN, SoundSource.BLOCKS, 1.6f, 0.9f);
        if (opening % 3 == 0) {
            int per = Math.max(1, seals.size() / 6);
            int from = (opening / 3) * per;
            for (int i = from; i < Math.min(seals.size(), from + per); i++) {
                BlockPos p = seals.get(i);
                MechanismBlockEntity.openSeal(level, p);
            }
            if (from + per >= seals.size()) {
                opening = -1;
                setChanged();
                return;
            }
        }
        opening++;
    }

    private void setBlockState(ServerLevel level, int s) {
        BlockState bs = level.getBlockState(worldPosition);
        if (bs.is(AncientBlocks.GUARDIAN_CORE) && bs.getValue(GuardianCoreBlock.STATE) != s) {
            level.setBlock(worldPosition, bs.setValue(GuardianCoreBlock.STATE, s), Block.UPDATE_ALL);
        }
    }

    /** A player uses the core: what it is; after a victory, a player who has not earned the reward may wake it again. */
    public void use(ServerLevel level, Player player) {
        String msg = switch (state) {
            case DORMANT -> "core_dormant";
            case ACTIVE -> "core_active";
            default -> eligible.contains(player.getUUID()) ? "core_claim" : "core_rematch";
        };
        player.displayClientMessage(Component.translatable("ancient.starhaven." + msg).withStyle(ChatFormatting.AQUA), true);
        if (state == DEFEATED && !eligible.contains(player.getUUID()) && !player.isCreative() && !player.isSpectator()) {
            List<Player> in = fighters(level);
            if (in.contains(player)) beginAwakening(level, in);
        }
    }
}

package com.starhaven.obsidian;

import com.starhaven.creature.CreatureSpawning;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tempest's lightning storms (Stage 6F): predictable, dangerous, and the source of the Lightning Harvester's power.
 *
 * <ul>
 * <li><b>Schedule</b> — deterministic from the game time, so the server, every client and the PDA agree: a storm every
 *     12 minutes, 4 minutes long, announced 45 s before (message and sound to everyone on Tempest), with a start and an
 *     all-clear message. {@link #intensity} ramps up and down over 15 s at either end.</li>
 * <li><b>Strikes</b> — during a storm, lightning falls around every player on Tempest (never in unloaded chunks): it
 *     seeks the nearest conductor — a lightning rod, the conductive spires, a harvester's rod — and only strikes open
 *     ground where there is none. A strike on open turf can fuse it to fulgurite. A strike on a conductor column above a
 *     Lightning Harvester charges it ({@link LightningHarvester#strike}).</li>
 * <li><b>Exposure</b> — a player standing under open sky on the plains, or worse on the storm highlands, draws strikes:
 *     static builds first (sparks, a crackle and a message, 2.5 s to react), then the bolt hits (3 hearts and a moment
 *     of fire). Safe: any roof, a habitat, a vehicle, the deep valleys, or a conductor standing taller than you within
 *     12 blocks (a lightning rod protects its surroundings).</li>
 * <li><b>Interference</b> — while a storm rages the suit HUD shows static (client side, from the same schedule).</li>
 * </ul>
 * Nothing is simulated where no one is: strikes only fall near players.
 */
public final class TempestStorms {

    public static final int CYCLE = 14_400, LENGTH = 4_800, WARNING = 900, OFFSET = 9_000, RAMP = 300;
    /** Seconds of crackling static before an exposed player is struck. */
    public static final int CHARGE_TICKS = 50;
    /** Tag of the storm's own (visual) bolts: the strike is handled here, not by the generic lightning hook. */
    public static final String BOLT_TAG = "starhaven_storm_bolt";

    /** Tests only: a forced intensity (null = the schedule). */
    @Nullable public static volatile Float forced;

    private static final Map<UUID, Integer> NEXT_STRIKE = new HashMap<>();
    private static final Map<UUID, Integer> CHARGING = new HashMap<>();

    private TempestStorms() {}

    // ------------------------------------------------------------------ schedule (pure, both sides)

    public static long phase(long gameTime) {
        return Math.floorMod(gameTime + OFFSET, (long) CYCLE);
    }

    /** 0 (clear) .. 1 (full storm). */
    public static float intensity(long gameTime) {
        Float f = forced;
        if (f != null) return f;
        long p = phase(gameTime);
        if (p >= LENGTH) return 0;
        return Mth.clamp(Math.min(p, LENGTH - p) / (float) RAMP, 0f, 1f);
    }

    public static boolean storm(long gameTime) {
        return intensity(gameTime) > 0;
    }

    /** Whether the 45-second warning is running. */
    public static boolean warning(long gameTime) {
        return forced == null && phase(gameTime) >= CYCLE - WARNING;
    }

    /** Seconds until the next storm starts (0 during a storm). */
    public static int secondsToStorm(long gameTime) {
        long p = phase(gameTime);
        return p < LENGTH ? 0 : (int) ((CYCLE - p) / 20);
    }

    /** Seconds the current storm still lasts (0 when clear). */
    public static int secondsLeft(long gameTime) {
        long p = phase(gameTime);
        return p < LENGTH ? (int) ((LENGTH - p) / 20) : 0;
    }

    // ------------------------------------------------------------------ server

    /** Called every tick for the Tempest level. */
    static void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 20 == 0) notices(level, now);
        float storm = intensity(now);
        if (storm <= 0) {
            CHARGING.clear();
            return;
        }
        RandomSource r = level.random;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            UUID id = p.getUUID();
            int next = NEXT_STRIKE.getOrDefault(id, 20 + r.nextInt(40)) - 1;
            if (next <= 0) {
                if (storm > 0.2f) strikeNear(level, p, r);
                next = (int) (25 + r.nextInt(50) / Math.max(0.3f, storm));
            }
            NEXT_STRIKE.put(id, next);
            exposure(level, p, storm, now);
        }
    }

    private static void notices(ServerLevel level, long now) {
        long p = phase(now);
        String key = null;
        if (p >= CYCLE - WARNING && p < CYCLE - WARNING + 20) key = "message.starhaven.tempest_storm_warning";
        else if (p < 20) key = "message.starhaven.tempest_storm_start";
        else if (p >= LENGTH && p < LENGTH + 20) key = "message.starhaven.tempest_storm_end";
        if (key == null || forced != null) return;
        for (ServerPlayer pl : level.players()) {
            boolean end = key.endsWith("end");
            pl.displayClientMessage(Component.translatable(key, LENGTH / 20 / 60, (CYCLE - LENGTH) / 20 / 60)
                .withStyle(end ? ChatFormatting.AQUA : ChatFormatting.GOLD), false);
            if (!end) pl.playNotifySound(ModSounds.OXYGEN_LOW, SoundSource.PLAYERS, 0.6f, 0.5f);
            Hints.show(pl, "tempest_storm");
            if (end && !pl.isSpectator()) com.starhaven.advancement.Milestones.award(pl, "obsidian_storm");
        }
    }

    /** Lightning somewhere 10..44 blocks from a player: the nearest conductor takes it, else the open ground. */
    static void strikeNear(ServerLevel level, ServerPlayer p, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2, d = 10 + r.nextDouble() * 34;
        int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
        if (!level.isLoaded(new BlockPos(x, 0, z))) return;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (top <= level.getMinBuildHeight() + 1) return;
        BlockPos ground = new BlockPos(x, top - 1, z);
        BlockPos rod = conductorTop(level, ground, 10);
        strike(level, rod != null ? rod : ground);
    }

    /** The top of the nearest conductor column (rod, spire, harvester rod) within {@code reach} blocks, or null. */
    @Nullable
    public static BlockPos conductorTop(ServerLevel level, BlockPos around, int reach) {
        BlockPos c = CreatureSpawning.nearestBlock(level, around.above(6), reach, 14, LightningHarvester::conductor);
        if (c == null) return null;
        BlockPos.MutableBlockPos m = c.mutable();
        for (int i = 0; i < 48 && LightningHarvester.conductor(level.getBlockState(m.above())); i++) m.move(0, 1, 0);
        return m.immutable();
    }

    /** A bolt hits the top of {@code struck}: the flash and thunder (visual bolt), fulgurite, harvesters, anyone right there. */
    public static void strike(ServerLevel level, BlockPos struck) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(struck.above()));
        bolt.setVisualOnly(true);
        bolt.addTag(BOLT_TAG);
        level.addFreshEntity(bolt);
        BlockState s = level.getBlockState(struck);
        if (!LightningHarvester.strike(level, struck)) {
            if (s.is(ObsidianBlocks.TEMPEST_TURF) && level.random.nextInt(3) == 0) {
                level.setBlockAndUpdate(struck, ObsidianBlocks.FULGURITE.defaultBlockState());
                if (!level.getBlockState(struck.above()).isAir() && !level.getBlockState(struck.above()).isSolid()) {
                    level.setBlockAndUpdate(struck.above(), Blocks.AIR.defaultBlockState());
                }
            }
        }
        AABB hit = new AABB(struck.above()).inflate(1.5, 2, 1.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, hit, e -> !(e instanceof com.starhaven.creature.Wildlife))) {
            if (e instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) continue;
            if (e.getVehicle() != null) continue;
            e.hurt(level.damageSources().lightningBolt(), 6f);
            e.igniteForSeconds(2);
        }
    }

    /** Whether a player stands where the storm can reach them: open sky, no vehicle, no habitat, not in a valley. */
    public static boolean exposed(ServerLevel level, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.getVehicle() != null) return false;
        BlockPos eye = BlockPos.containing(p.getEyePosition());
        if (!level.canSeeSky(eye)) return false;
        if (HabitatManager.get(level).interiorAt(eye) != null) return false;
        return !inValley(level, p.blockPosition());
    }

    public static boolean inValley(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals("tempest_valleys")).orElse(false)
            || pos.getY() < ObsidianTerrain.TEMPEST_VALLEY_FLOOR + 6;
    }

    public static boolean onHighlands(ServerLevel level, BlockPos pos) {
        return pos.getY() >= 100
            || level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals("tempest_highlands")).orElse(false);
    }

    /** A conductor column within 12 blocks whose top stands above the player's head takes the strike for them. */
    public static boolean protectedByRod(ServerLevel level, ServerPlayer p) {
        BlockPos top = conductorTop(level, p.blockPosition(), 12);
        return top != null && top.getY() >= p.getEyeY();
    }

    private static void exposure(ServerLevel level, ServerPlayer p, float storm, long now) {
        UUID id = p.getUUID();
        Integer charge = CHARGING.get(id);
        if (charge != null) {
            if (!exposed(level, p) || protectedByRod(level, p)) {
                CHARGING.remove(id);
                p.displayClientMessage(Component.translatable("message.starhaven.tempest_static_gone").withStyle(ChatFormatting.AQUA), true);
                return;
            }
            if (charge % 10 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.4, 0.8, 0.4, 0.05);
                level.playSound(null, p.blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 0.5f, 1.6f + charge * 0.004f);
            }
            if (charge <= 0) {
                CHARGING.remove(id);
                strike(level, p.blockPosition().below());
                p.displayClientMessage(Component.translatable("message.starhaven.tempest_struck").withStyle(ChatFormatting.RED), true);
                return;
            }
            CHARGING.put(id, charge - 1);
            return;
        }
        if (storm < 0.6f || Math.floorMod(now + id.hashCode(), 40L) != 0 || !exposed(level, p) || protectedByRod(level, p)) return;
        int odds = onHighlands(level, p.blockPosition()) ? 5 : 12;
        if (level.random.nextInt(odds) != 0) return;
        CHARGING.put(id, CHARGE_TICKS);
        p.displayClientMessage(Component.translatable("message.starhaven.tempest_static").withStyle(ChatFormatting.GOLD), true);
        Hints.show(p, "tempest_lightning");
    }

    /** Tests: whether a player is currently charging up for a strike. */
    public static boolean charging(ServerPlayer p) {
        return CHARGING.containsKey(p.getUUID());
    }

    public static void forget(ServerPlayer p) {
        CHARGING.remove(p.getUUID());
        NEXT_STRIKE.remove(p.getUUID());
    }
}

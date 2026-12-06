package com.starhaven.deepspace;

import com.mojang.serialization.MapCodec;
import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The hazards of Threshold Station (Stage 6H); there were three until radiation was removed (DECISIONS 114). Each is bounded (it acts only within a stated radius of its block)
 * and telegraphed (a visible and audible sign from further away, and an action-bar warning at the edge of a wider ring
 * before the dangerous one; the first time, a hint explains it):
 * <ul>
 *   <li><b>Hull breach</b> — the habitation ring's reserve tanks still bleed through a torn wall. Within
 *       {@value #BREACH_PULL} blocks the outflow drags you toward the tear (stronger the closer you are); within 1.5 blocks
 *       it abrades the suit (1 damage every 2 s). Sneaking means holding the handrails: no drag. A Structural Panel used
 *       on the tear seals it for good (it becomes hull). Warning ring {@value #BREACH_WARN}.</li>
 *   <li><b>Cracked reactor core</b> ({@code leaking_reactor_core}, id kept) — it used to leak radiation. With radiation
 *       removed it is a cold, harmless wreck: a faint glow and hum, nothing more. Old stations keep the block.</li>
 *   <li><b>Unstable power arcs</b> — broken conduits that still hold charge. Every {@value #ARC_PERIOD} ticks a conduit
 *       crackles for {@value #ARC_WARN_TICKS} ticks (sparks, sound, it glows), then discharges into anyone within
 *       {@value #ARC_RADIUS} blocks (3 damage). A pickaxe takes a conduit apart between discharges (it drops salvage).
 *       Warning ring {@value #ARC_WARN}.</li>
 * </ul>
 */
public final class Hazards {

    public static final int BREACH_PULL = 6, BREACH_WARN = 10;
    /** How far the cracked core's faint glow reaches (it harms nobody since radiation was removed). */
    public static final int LEAK_RADIUS = 7;
    public static final double ARC_RADIUS = 2.5;
    public static final int ARC_WARN = 6, ARC_PERIOD = 100, ARC_WARN_TICKS = 30, ARC_DAMAGE = 3;

    /** Last game tick each player was warned about a hazard kind (warnings at most every 3 s). */
    private static final Map<UUID, Long> WARNED = new ConcurrentHashMap<>();

    private Hazards() {}

    static boolean affected(ServerPlayer p) {
        return !p.isCreative() && !p.isSpectator() && p.isAlive();
    }

    static List<ServerPlayer> near(ServerLevel level, BlockPos pos, double r) {
        Vec3 c = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(r), p -> p.position().add(0, 0.9, 0).distanceTo(c) <= r);
    }

    static void warn(ServerPlayer p, String key, String hint, Object... args) {
        long now = p.serverLevel().getGameTime();
        Long last = WARNED.get(p.getUUID());
        if (last != null && now - last < 60 && now >= last) return;
        WARNED.put(p.getUUID(), now);
        p.displayClientMessage(Component.translatable("message.starhaven.deep." + key, args).withStyle(ChatFormatting.GOLD), true);
        Hints.show(p, hint);
    }

    // ------------------------------------------------------------------ hull breach

    /** Pull toward a breach at distance {@code d} (blocks per tick, applied every 2 ticks): 0 outside the radius. */
    public static double breachPull(double d) {
        if (d > BREACH_PULL) return 0;
        return 0.012 + 0.03 * (1 - d / BREACH_PULL);
    }

    public static class BreachBlock extends Emitter.EmitterBlock {
        public static final MapCodec<BreachBlock> CODEC = simpleCodec(BreachBlock::new);

        public BreachBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
            long t = level.getGameTime() + pos.hashCode();
            Vec3 c = Vec3.atCenterOf(pos);
            if (t % 4 == 0) {
                // the outflow: streams of vapour drawn toward the tear from all around (visible well beyond the pull)
                for (int i = 0; i < 3; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2, b = (level.random.nextDouble() - 0.5) * Math.PI;
                    double r = 3 + level.random.nextDouble() * 5;
                    Vec3 from = c.add(Math.cos(a) * Math.cos(b) * r, Math.sin(b) * r, Math.sin(a) * Math.cos(b) * r);
                    Vec3 v = c.subtract(from).normalize().scale(0.35);
                    level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1.0);
                }
            }
            if (t % 40 == 0) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.5f);
            if (t % 2 != 0) return;
            for (ServerPlayer p : near(level, pos, BREACH_WARN)) {
                if (!affected(p)) continue;
                double d = p.position().add(0, 0.9, 0).distanceTo(c);
                warn(p, d <= BREACH_PULL ? "breach_pull" : "breach_warn", "hull_breach");
                if (p.isShiftKeyDown()) continue;    // holding the handrails
                double pull = breachPull(d);
                if (pull <= 0) continue;
                Vec3 v = c.subtract(p.position().add(0, 0.9, 0)).normalize().scale(pull * 2);
                p.push(v.x, v.y, v.z);
                p.hurtMarked = true;
                if (d < 1.5 && t % 40 == 0) p.hurt(level.damageSources().flyIntoWall(), 1.0f);
            }
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(ModItems.STRUCTURAL_PANEL)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.setBlockAndUpdate(pos, DeepSpaceBlocks.DERELICT_HULL.defaultBlockState());
            level.playSound(null, pos, ModSounds.HATCH, SoundSource.BLOCKS, 1.0f, 0.8f);
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.starhaven.deep.breach_sealed").withStyle(ChatFormatting.GREEN), true);
                Milestones.award(sp, "deep_space_patch");
            }
            return ItemInteractionResult.CONSUME;
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.starhaven.deep.breach_how")
                .withStyle(ChatFormatting.GOLD), true);
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ the cracked reactor core (inert)

    public static class ReactorBlock extends Emitter.EmitterBlock {
        public static final MapCodec<ReactorBlock> CODEC = simpleCodec(ReactorBlock::new);

        public ReactorBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
            long t = level.getGameTime() + pos.hashCode();
            Vec3 c = Vec3.atCenterOf(pos);
            // a cold wreck: now and then a faint mote of light and a low hum, no warning and no harm
            if (t % 40 == 0) level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.6, c.z, 1, 0.3, 0.3, 0.3, 0.01);
            if (t % 120 == 0) level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.4f, 0.5f);
        }
    }

    // ------------------------------------------------------------------ power arcs

    /** Where a conduit is in its cycle: "charging", "warning" (crackling, glowing) or "discharge" (the tick it fires). */
    public static String arcPhase(int phase) {
        if (phase == ARC_PERIOD - 1) return "discharge";
        if (phase >= ARC_PERIOD - 1 - ARC_WARN_TICKS) return "warning";
        return "charging";
    }

    public static class ArcBlock extends Emitter.EmitterBlock {
        public static final MapCodec<ArcBlock> CODEC = simpleCodec(ArcBlock::new);

        public ArcBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
            int phase = Emitter.phase(level, pos, ARC_PERIOD);
            String what = arcPhase(phase);
            Emitter.setActive(level, pos, state, !what.equals("charging"));
            Vec3 c = Vec3.atCenterOf(pos);
            if (what.equals("warning")) {
                if (phase % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 6, 0.6, 0.6, 0.6, 0.05);
                if (phase % 10 == 0) level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.8f, 1.8f);
                if (phase % 10 == 0) for (ServerPlayer p : near(level, pos, ARC_WARN)) if (affected(p)) warn(p, "arc_warn", "power_arcs", ARC_WARN / 2);
            } else if (what.equals("discharge")) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 40, ARC_RADIUS * 0.5, ARC_RADIUS * 0.5, ARC_RADIUS * 0.5, 0.3);
                level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.5f, 1.6f);
                for (ServerPlayer p : near(level, pos, ARC_RADIUS)) {
                    if (!affected(p)) continue;
                    p.hurt(level.damageSources().lightningBolt(), ARC_DAMAGE);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    Vec3 away = p.position().subtract(c).normalize().scale(0.6);
                    p.push(away.x, away.y + 0.1, away.z);
                    p.hurtMarked = true;
                    p.displayClientMessage(Component.translatable("message.starhaven.deep.arc_hit").withStyle(ChatFormatting.RED), true);
                }
            }
        }
    }
}

package com.starhaven.deepspace;

import com.mojang.serialization.MapCodec;
import com.starhaven.discovery.Discovery;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * The four scientific anomalies of the deep-space places (Stage 6H). Each is a phenomenon with its own observable effect
 * and its own way of being observed, and each gives something different when scanned (a scanner discovery; the
 * blueprints and survey it unlocks are listed in docs/STAGE6_DEEPSPACE.md):
 * <ul>
 *   <li><b>Gravity eddy</b> (Outer Belt Graveyard) — a knot of bent space that gathered the wrecks: everything loose
 *       within {@value #EDDY_RADIUS} blocks slowly circles it, harder during its surges. Scannable at any time.</li>
 *   <li><b>Plasma lattice</b> (Ember Nebula) — a frame of ionised filaments that discharges every
 *       {@value #LATTICE_PERIOD} ticks: a flash, sparks and a harmless static glow on anyone within
 *       {@value #LATTICE_RADIUS} blocks. Its structure shows only in a discharge: scan it then.</li>
 *   <li><b>Signal source</b> (Threshold Station) — the station's comms mast still repeats a signal nobody sent: every
 *       {@value #SIGNAL_PERIOD} ticks a burst of tones heard by suit radios within {@value #SIGNAL_RADIUS} blocks. Scan it
 *       while it transmits to decode it (the key to the Erebus survey).</li>
 *   <li><b>Strange object</b> (above Corvane, near the ark) — a smooth, lightless ovoid. Every {@value #OBJECT_PERIOD}
 *       ticks it wakes: within {@value #OBJECT_RADIUS} blocks time runs slow (you move slowly, drift gently, dropped
 *       items hang still). It answers the scanner only while awake.</li>
 * </ul>
 * All effects are bounded to their radius, harmless, and run only while the chunk is loaded.
 */
public final class Anomalies {

    public static final BooleanProperty ACTIVE = Emitter.ACTIVE;

    public static final int EDDY_RADIUS = 12, EDDY_PERIOD = 400, EDDY_SURGE = 100;
    public static final int LATTICE_RADIUS = 4, LATTICE_PERIOD = 240, LATTICE_FLASH = 40;
    public static final int SIGNAL_RADIUS = 24, SIGNAL_PERIOD = 300, SIGNAL_BURST = 60;
    public static final int OBJECT_RADIUS = 6, OBJECT_PERIOD = 600, OBJECT_AWAKE = 120;

    private Anomalies() {}

    /** Scan targets: discovery ids are {@code anomaly_<kind>}; three answer only in their active phase. */
    public static final List<Discovery> DISCOVERIES = List.of(
        new Discovery("anomaly_gravity_eddy", "derelict_field", ModItems.SALVAGED_COMPONENTS, s -> s.is(DeepSpaceBlocks.GRAVITY_EDDY)),
        new Discovery("anomaly_plasma_lattice", "ember_nebula", DeepSpaceItems.NEBULAR_GAS,
            s -> s.is(DeepSpaceBlocks.PLASMA_LATTICE) && s.getValue(ACTIVE)),
        new Discovery("anomaly_signal_source", "abandoned_station", DeepSpaceItems.STATION_ARCHIVE,
            s -> s.is(DeepSpaceBlocks.SIGNAL_SOURCE) && s.getValue(ACTIVE)),
        new Discovery("anomaly_strange_object", "elysian_derelict", DeepSpaceItems.ARK_SEED_CORE,
            s -> s.is(DeepSpaceBlocks.STRANGE_OBJECT) && s.getValue(ACTIVE)));

    /** The discovery id that decodes the signal (the Erebus survey needs it). */
    public static final String SIGNAL = "anomaly_signal_source";

    public static class AnomalyBlock extends Emitter.EmitterBlock {
        public static final MapCodec<AnomalyBlock> CODEC = simpleCodec(AnomalyBlock::new);

        public AnomalyBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
            if (state.is(DeepSpaceBlocks.GRAVITY_EDDY)) eddy(level, pos, state);
            else if (state.is(DeepSpaceBlocks.PLASMA_LATTICE)) lattice(level, pos, state);
            else if (state.is(DeepSpaceBlocks.SIGNAL_SOURCE)) signal(level, pos, state);
            else if (state.is(DeepSpaceBlocks.STRANGE_OBJECT)) object(level, pos, state);
        }
    }

    private static boolean subject(Entity e) {
        if (e instanceof ServerPlayer p) return Hazards.affected(p) && p.getVehicle() == null;
        return e instanceof ItemEntity;
    }

    // ------------------------------------------------------------------ gravity eddy

    /** Velocity an eddy adds each 2 ticks at distance d (tangential, inward): stronger in a surge, none outside. */
    public static double[] eddyPush(double d, boolean surge) {
        if (d > EDDY_RADIUS || d < 0.5) return new double[]{0, 0};
        double k = (surge ? 2.0 : 1.0) * (1 - d / EDDY_RADIUS);
        return new double[]{0.012 + 0.02 * k, 0.006 * k};
    }

    static void eddy(ServerLevel level, BlockPos pos, BlockState state) {
        int phase = Emitter.phase(level, pos, EDDY_PERIOD);
        boolean surge = phase < EDDY_SURGE;
        Emitter.setActive(level, pos, state, surge);
        Vec3 c = Vec3.atCenterOf(pos);
        long t = level.getGameTime();
        if (t % 3 == 0) {
            // a slow spiral of violet motes (visible from far away)
            for (int i = 0; i < 4; i++) {
                double a = (t * 0.05 + i * Math.PI / 2) % (Math.PI * 2), r = 2 + (t / 3 + i * 7) % 10;
                level.sendParticles(ParticleTypes.PORTAL, c.x + Math.cos(a) * r, c.y + Math.sin(t * 0.02 + i) * 1.5, c.z + Math.sin(a) * r,
                    0, -Math.sin(a) * 0.3, 0, Math.cos(a) * 0.3, 1.0);
            }
        }
        if (surge && phase % 40 == 0) level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 1.0f, 0.5f);
        if (t % 2 != 0) return;
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(EDDY_RADIUS), Anomalies::subject)) {
            Vec3 rel = e.position().subtract(c);
            double d = rel.length();
            double[] push = eddyPush(d, surge);
            if (push[0] == 0) continue;
            Vec3 flat = new Vec3(rel.x, 0, rel.z);
            if (flat.lengthSqr() < 1e-4) continue;
            Vec3 tangent = new Vec3(-flat.z, 0, flat.x).normalize().scale(push[0]);
            Vec3 inward = rel.normalize().scale(-push[1]);
            e.push(tangent.x + inward.x, inward.y, tangent.z + inward.z);
            e.hurtMarked = true;
            if (e instanceof ItemEntity item) item.setNoGravity(true);
            if (e instanceof ServerPlayer p && t % 40 == 0) {
                p.displayClientMessage(Component.translatable("message.starhaven.deep.eddy").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                Hints.show(p, "anomaly");
            }
        }
    }

    // ------------------------------------------------------------------ plasma lattice

    static void lattice(ServerLevel level, BlockPos pos, BlockState state) {
        int phase = Emitter.phase(level, pos, LATTICE_PERIOD);
        boolean flash = phase < LATTICE_FLASH;
        Emitter.setActive(level, pos, state, flash);
        Vec3 c = Vec3.atCenterOf(pos);
        if (!flash) {
            if (phase % 10 == 0) level.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.55f, 0.25f), 1.2f), c.x, c.y, c.z, 2, 0.8, 0.8, 0.8, 0);
            if (phase == LATTICE_PERIOD - 30) level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8f, 1.6f);
            return;
        }
        if (phase % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 12, 1.5, 1.5, 1.5, 0.2);
        if (phase == 0) {
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5f, 0.6f);
        }
        if (phase % 10 != 0) return;
        for (ServerPlayer p : Hazards.near(level, pos, LATTICE_RADIUS * 3)) {
            if (!Hazards.affected(p)) continue;
            Hints.show(p, "anomaly");
            if (p.position().add(0, 0.9, 0).distanceTo(c) <= LATTICE_RADIUS) {
                p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false, true));
                p.displayClientMessage(Component.translatable("message.starhaven.deep.lattice_static").withStyle(ChatFormatting.GOLD), true);
            } else {
                p.displayClientMessage(Component.translatable("message.starhaven.deep.lattice").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    // ------------------------------------------------------------------ the signal

    static void signal(ServerLevel level, BlockPos pos, BlockState state) {
        int phase = Emitter.phase(level, pos, SIGNAL_PERIOD);
        boolean burst = phase < SIGNAL_BURST;
        Emitter.setActive(level, pos, state, burst);
        if (!burst) return;
        Vec3 c = Vec3.atCenterOf(pos);
        // three short tones and a long one: 0, 10, 20, then 32..44
        if (phase == 0 || phase == 10 || phase == 20) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 3.0f, 1.4f);
        if (phase == 32) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 3.0f, 0.7f);
        if (phase % 5 == 0) {
            // an expanding ring of cyan light around the mast
            double r = 1 + phase * 0.25;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                level.sendParticles(ParticleTypes.GLOW, c.x + Math.cos(a) * r, c.y + 0.5, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        if (phase % 20 != 0) return;
        for (ServerPlayer p : Hazards.near(level, pos, SIGNAL_RADIUS)) {
            if (p.isSpectator()) continue;
            p.displayClientMessage(Component.translatable("message.starhaven.deep.signal").withStyle(ChatFormatting.AQUA), true);
            Hints.show(p, "anomaly");
        }
    }

    // ------------------------------------------------------------------ the strange object

    static void object(ServerLevel level, BlockPos pos, BlockState state) {
        int phase = Emitter.phase(level, pos, OBJECT_PERIOD);
        boolean awake = phase < OBJECT_AWAKE;
        Emitter.setActive(level, pos, state, awake);
        Vec3 c = Vec3.atCenterOf(pos);
        if (!awake) {
            if (phase % 40 == 0) level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 3, 1.5, 1.5, 1.5, 0);
            return;
        }
        if (phase == 0) level.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 1.5f, 0.5f);
        if (phase % 4 == 0) level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 3, OBJECT_RADIUS * 0.5, OBJECT_RADIUS * 0.5,
            OBJECT_RADIUS * 0.5, 0.002);
        if (phase % 5 != 0) return;
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(OBJECT_RADIUS),
            e -> e.position().distanceTo(c) <= OBJECT_RADIUS && subject(e))) {
            if (e instanceof ItemEntity item) {
                item.setNoGravity(true);
                item.setDeltaMovement(Vec3.ZERO);
            } else if (e instanceof ServerPlayer p) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, true, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, true, false, true));
                p.setDeltaMovement(p.getDeltaMovement().scale(0.5));
                p.hurtMarked = true;
                if (phase % 40 == 0) p.displayClientMessage(Component.translatable("message.starhaven.deep.object").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                Hints.show(p, "anomaly");
            }
        }
    }
}

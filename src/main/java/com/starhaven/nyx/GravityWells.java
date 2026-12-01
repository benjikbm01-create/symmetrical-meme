package com.starhaven.nyx;

import com.mojang.serialization.MapCodec;
import com.starhaven.guide.Hints;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Umbra's gravity wells (Stage 6G): bounded, understandable zones of weak gravity. Each well is a glowing
 * {@code gravity_well_core} block; the zone is the upright cylinder above it — {@link #RADIUS} blocks around its centre,
 * from the core's top up {@link #HEIGHT} blocks — marked by the core's light and a column of rising violet motes.
 * Inside, a player jumps high and falls softly (Jump Boost III and Slow Falling, refreshed twice a second, gone a
 * second after leaving), and a jump that carries upward turns into a slow lift (Levitation III) that keeps rising
 * until the player sneaks or leaves the column (then Slow Falling brings them down gently); the action bar says so. Blocks, building, saving and walking are untouched: nothing but
 * those two ordinary effects changes. A core can be mined (iron pickaxe) and placed elsewhere to make a lift well of
 * your own on Umbra; away from Umbra's distorted field a core is inert (it glows, nothing more). Cores only act while
 * their chunk is loaded (in memory: nothing is saved).
 */
public final class GravityWells {

    public static final double RADIUS = 3.5;
    public static final int HEIGHT = 24;

    /** Loaded cores per dimension (memory only; rebuilt as chunks load). */
    private static final Map<ResourceKey<Level>, Set<BlockPos>> CORES = new ConcurrentHashMap<>();
    /** Each player's height at the last check (to tell a jump that carries upward). */
    private static final Map<java.util.UUID, Double> LAST_Y = new ConcurrentHashMap<>();
    /** Levitation amplifier of the lift (2: about 2.7 blocks a second). */
    public static final int LIFT = 2;
    /** Last tick each player was told about a well (no message spam). */
    private static final Map<java.util.UUID, Long> TOLD = new ConcurrentHashMap<>();

    private GravityWells() {}

    /** Only Umbra's distorted field makes a core resonate. */
    public static boolean active(ResourceKey<Level> dimension) {
        return dimension.equals(Planets.UMBRA_KEY);
    }

    /** Whether {@code pos} lies in the zone of a core at {@code core}: the bounded cylinder above it. */
    public static boolean inZone(BlockPos core, Vec3 pos) {
        double dx = pos.x - (core.getX() + 0.5), dz = pos.z - (core.getZ() + 0.5);
        double dy = pos.y - (core.getY() + 1);
        return dx * dx + dz * dz <= RADIUS * RADIUS && dy >= 0 && dy <= HEIGHT;
    }

    /** The loaded core whose zone holds {@code pos}, or null. */
    @Nullable
    public static BlockPos wellAt(Level level, Vec3 pos) {
        Set<BlockPos> cores = CORES.get(level.dimension());
        if (cores == null) return null;
        for (BlockPos c : cores) if (inZone(c, pos) && level.getBlockState(c).is(NyxBlocks.GRAVITY_WELL_CORE)) return c;
        return null;
    }

    /** The nearest loaded core within {@code range} blocks, or null. */
    @Nullable
    public static BlockPos nearest(Level level, Vec3 pos, double range) {
        Set<BlockPos> cores = CORES.get(level.dimension());
        if (cores == null) return null;
        BlockPos best = null;
        double bd = range * range;
        for (BlockPos c : cores) {
            double d = c.getCenter().distanceToSqr(pos);
            if (d < bd) {
                bd = d;
                best = c;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ the core block

    public static final class CoreBlock extends BaseEntityBlock {
        public CoreBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return simpleCodec(CoreBlock::new);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new CoreBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != NyxContent.GRAVITY_WELL_CORE_BE) return null;
            return (l, p, s, be) -> ((CoreBlockEntity) be).serverTick((ServerLevel) l, p);
        }

        /** The visible marker: violet motes rising through the whole column, thickest near the core. */
        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!active(level.dimension())) return;
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = RADIUS * Math.sqrt(random.nextDouble());
                double h = 1 + HEIGHT * Math.pow(random.nextDouble(), 1.6);
                level.addParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5 + Math.cos(a) * r,
                    pos.getY() + h, pos.getZ() + 0.5 + Math.sin(a) * r, 0, i == 0 ? 0.04 : 0.0, 0);
            }
            // the rim of the zone at the ground: a faint ring
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(ParticleTypes.WITCH, pos.getX() + 0.5 + Math.cos(a) * RADIUS, pos.getY() + 1.1, pos.getZ() + 0.5 + Math.sin(a) * RADIUS, 0, 0.02, 0);
        }
    }

    public static final class CoreBlockEntity extends BlockEntity {
        public CoreBlockEntity(BlockPos pos, BlockState state) {
            super(NyxContent.GRAVITY_WELL_CORE_BE, pos, state);
        }

        void serverTick(ServerLevel level, BlockPos pos) {
            if (!active(level.dimension())) return;
            CORES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
            if ((level.getGameTime() + pos.asLong()) % 10 != 0) return;
            AABB box = new AABB(pos.getX() + 0.5 - RADIUS, pos.getY() + 1, pos.getZ() + 0.5 - RADIUS,
                pos.getX() + 0.5 + RADIUS, pos.getY() + 1 + HEIGHT, pos.getZ() + 0.5 + RADIUS);
            for (Player p : level.getEntitiesOfClass(Player.class, box, pl -> inZone(pos, pl.position()) && !pl.isSpectator())) {
                apply(level, p);
            }
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            if (level != null) {
                Set<BlockPos> s = CORES.get(level.dimension());
                if (s != null) s.remove(worldPosition);
            }
        }
    }

    /** Weak gravity for a player inside a well (also used by the GameTest). */
    public static void apply(ServerLevel level, Player p) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 25, 2, true, false, true));
        // the lift: a jump that carries you upward keeps rising (Levitation) until you sneak or leave the column
        Double lastY = LAST_Y.put(p.getUUID(), p.getY());
        boolean rising = !p.onGround() && lastY != null && p.getY() > lastY + 0.15;
        if (p.isShiftKeyDown()) {
            p.removeEffect(MobEffects.LEVITATION);
        } else if (rising || (!p.onGround() && p.hasEffect(MobEffects.LEVITATION))) {
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, LIFT, true, false, true));
        }
        if (p instanceof ServerPlayer sp) {
            long now = level.getGameTime();
            Long last = TOLD.get(sp.getUUID());
            if (last == null || now - last > 100 || now < last) {
                sp.displayClientMessage(Component.translatable("message.starhaven.gravity_well").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            TOLD.put(sp.getUUID(), now);
            Hints.show(sp, "gravity_well");
            com.starhaven.advancement.Milestones.award(sp, "nyx_gravity_well");
        }
    }

    // ------------------------------------------------------------------ the Gravimeter

    /** Handheld gravimeter: reads the local gravity and points to the nearest gravity well within 96 blocks. */
    public static final class Gravimeter extends Item {
        public Gravimeter(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide()) {
                double g = Planets.gravity(level);
                BlockPos in = wellAt(level, player.position());
                Component line;
                if (in != null) {
                    line = Component.translatable("message.starhaven.gravimeter_in_well", String.format("%.2f", g),
                        (int) Math.ceil(in.getY() + 1 + HEIGHT - player.getY()));
                } else {
                    BlockPos n = nearest(level, player.position(), 96);
                    if (n == null) {
                        line = Component.translatable("message.starhaven.gravimeter_none", String.format("%.2f", g));
                    } else {
                        double dx = n.getX() + 0.5 - player.getX(), dz = n.getZ() + 0.5 - player.getZ();
                        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                        line = Component.translatable("message.starhaven.gravimeter_well", String.format("%.2f", g), dist,
                            Component.translatable("direction.starhaven." + compass(dx, dz)));
                    }
                }
                player.displayClientMessage(line.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
                player.getCooldowns().addCooldown(this, 10);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("tooltip.starhaven.gravimeter").withStyle(ChatFormatting.GRAY));
        }
    }

    /** One of eight compass points for a horizontal offset (north = -z). */
    public static String compass(double dx, double dz) {
        double deg = Math.toDegrees(Math.atan2(dx, -dz));
        int i = (int) Math.round(((deg % 360) + 360) % 360 / 45.0) % 8;
        return new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"}[i];
    }
}

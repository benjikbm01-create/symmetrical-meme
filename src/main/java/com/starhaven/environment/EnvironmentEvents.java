package com.starhaven.environment;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Suits;
import com.starhaven.world.Planets;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Stage 7H — environmental events (§72): a small set of dangers that come with a clear warning well before they hit and
 * that preparation answers, never chores. They happen only in a world where someone is (time stands still for them
 * otherwise), are decided on the server, and can be switched off with the game rule
 * {@code starhavenEnvironmentalEvents} (which also stops new Mars dust storms and the Jovian radiation storms).
 * <ul>
 *   <li><b>Solar flare</b> (the inner system's airless worlds and orbits): a {@value #FLARE_WARNING_S} s warning, then
 *       {@value #FLARE_ACTIVE_S} s of hard radiation. Outdoors it builds a radiation dose fast (Radiation Shielding cuts
 *       it by four); inside a habitat it builds slowly, and not at all in a habitat with Radiation Lining, under three
 *       blocks of roof, or aboard a craft. Solar panels trip off while it lasts: batteries are the backup power.</li>
 *   <li><b>Meteor shower</b> (airless worlds and orbits): a {@value #METEOR_WARNING_S} s warning, then
 *       {@value #METEOR_ACTIVE_S} s of small impacts near anyone standing under the open sky. An impact hurts what
 *       stands next to it and may leave a few iron fragments; it never breaks a block, so bases are never damaged.
 *       Any roof is shelter.</li>
 *   <li><b>Dust storms</b> on Mars are the existing {@code MarsWeather} (warning banner, solar output down, visibility);
 *       7H adds the game rule, a handbook chapter and the readiness lines on the Habitat Overview.</li>
 * </ul>
 */
public final class EnvironmentEvents {

    public static final String RULE_NAME = "starhavenEnvironmentalEvents";
    public static GameRules.Key<GameRules.BooleanValue> RULE;

    public static final int FLARE_WARNING_S = 60, FLARE_ACTIVE_S = 90, METEOR_WARNING_S = 90, METEOR_ACTIVE_S = 60;
    /** Time with someone present between two events in one world: 45 to 90 minutes. */
    public static final int GAP_MIN_S = 45 * 60, GAP_SPREAD_S = 45 * 60;
    /** The first event comes no sooner than this after someone first arrives. */
    public static final int FIRST_GAP_S = 30 * 60;

    public enum Kind {
        SOLAR_FLARE, METEOR_SHOWER;

        public String key() {
            return name().toLowerCase();
        }

        public int warning() {
            return this == SOLAR_FLARE ? FLARE_WARNING_S : METEOR_WARNING_S;
        }

        public int active() {
            return this == SOLAR_FLARE ? FLARE_ACTIVE_S : METEOR_ACTIVE_S;
        }
    }

    public enum Phase { NONE, WARNING, ACTIVE }

    /** Where flares reach: airless or thin-aired worlds and orbits of the inner system. */
    private static final Set<ResourceKey<Level>> FLARE_WORLDS = Set.of(Planets.MOON_KEY, Planets.EARTH_ORBIT_KEY, Planets.LUNAR_ORBIT_KEY,
        Planets.MARS_KEY, Planets.MARS_ORBIT_KEY, Planets.MERCURY_KEY, Planets.ASTEROID_BELT_KEY);
    /** Where meteors fall: worlds with no air to burn them up. */
    private static final Set<ResourceKey<Level>> METEOR_WORLDS = Set.of(Planets.MOON_KEY, Planets.EARTH_ORBIT_KEY, Planets.LUNAR_ORBIT_KEY,
        Planets.MARS_ORBIT_KEY, Planets.MERCURY_KEY, Planets.ASTEROID_BELT_KEY);

    /** The HUD banner: which event, which phase, seconds left in it ("" / NONE clears the banner). */
    public record Banner(String kind, int phase, int seconds) implements CustomPacketPayload {
        public static final Type<Banner> TYPE = new Type<>(Starhaven.id("environment_event"));
        public static final StreamCodec<ByteBuf, Banner> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Banner::kind,
            ByteBufCodecs.VAR_INT, Banner::phase, ByteBufCodecs.VAR_INT, Banner::seconds, Banner::new);

        @Override
        public Type<Banner> type() {
            return TYPE;
        }
    }

    private EnvironmentEvents() {}

    public static void init() {
        RULE = GameRuleRegistry.register(RULE_NAME, GameRules.Category.MISC, GameRuleFactory.createBooleanRule(true));
        PayloadTypeRegistry.playS2C().register(Banner.TYPE, Banner.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 20 == 0) tick(level);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD
            .register((player, origin, destination) -> arrived(player));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN
            .register((handler, sender, server) -> arrived(handler.getPlayer()));
    }

    /** Whether environmental events (and new dust/radiation storms) are on for this server. */
    public static boolean enabled(ServerLevel level) {
        return RULE == null || level.getServer().getGameRules().getBoolean(RULE);
    }

    /**
     * GameTests only: the test level, which then counts as a world with flares and meteors (the GameTest server has no
     * Moon or orbit). Set and cleared within one test tick, so no other test ever sees an event. Null in play.
     */
    public static volatile ResourceKey<Level> testWorld;

    public static boolean flares(Level level) {
        return FLARE_WORLDS.contains(level.dimension()) || level.dimension().equals(testWorld);
    }

    public static boolean meteors(Level level) {
        return METEOR_WORLDS.contains(level.dimension()) || level.dimension().equals(testWorld);
    }

    /** Called once a second for every loaded world. */
    static void tick(ServerLevel level) {
        step(level, !level.players().isEmpty());
    }

    /**
     * One second of a world's event clock. {@code present}: someone is in this world (the tick passes whether the world
     * has players; the tests pass it directly). Without anyone present nothing happens and nothing advances.
     */
    public static void step(ServerLevel level, boolean present) {
        if (!flares(level) && !meteors(level)) return;
        EnvironmentState state = EnvironmentState.get(level);
        if (!present) return;                                // nobody here: nothing happens, nothing advances
        if (state.phase == Phase.NONE && !enabled(level)) return;
        state.clock++;
        state.setDirty();
        if (state.phase == Phase.NONE) {
            if (state.nextAt == 0) state.nextAt = state.clock + FIRST_GAP_S + level.random.nextInt(GAP_SPREAD_S);
            if (state.clock >= state.nextAt) start(level, pick(level));
            return;
        }
        if (--state.left <= 0) {
            if (state.phase == Phase.WARNING) {
                enter(level, state, state.kind, Phase.ACTIVE);
            } else {
                end(level, state);
            }
            return;
        }
        if (state.phase == Phase.ACTIVE) {
            if (state.kind == Kind.METEOR_SHOWER) meteors(level, state);
            if (state.kind == Kind.SOLAR_FLARE && state.left % 15 == 0) flareReminder(level);
        }
        if (state.left % 5 == 0) sync(level, state);
    }

    private static Kind pick(ServerLevel level) {
        boolean f = flares(level), m = meteors(level);
        if (f && m) return level.random.nextBoolean() ? Kind.SOLAR_FLARE : Kind.METEOR_SHOWER;
        return f ? Kind.SOLAR_FLARE : Kind.METEOR_SHOWER;
    }

    /** Starts an event's warning now (also what the automated tests use). Returns false where it cannot happen. */
    public static boolean start(ServerLevel level, Kind kind) {
        if (kind == Kind.SOLAR_FLARE ? !flares(level) : !meteors(level)) return false;
        EnvironmentState state = EnvironmentState.get(level);
        enter(level, state, kind, Phase.WARNING);
        return true;
    }

    private static void enter(ServerLevel level, EnvironmentState state, Kind kind, Phase phase) {
        state.kind = kind;
        state.phase = phase;
        state.left = phase == Phase.WARNING ? kind.warning() : kind.active();
        if (phase == Phase.ACTIVE) state.count++;
        state.setDirty();
        Starhaven.LOG.info("[environment] {} in {}: {} ({} s)", kind.key(), level.dimension().location(), phase, state.left);
        for (ServerPlayer p : level.players()) {
            if (phase == Phase.WARNING) {
                p.displayClientMessage(Component.translatable("message.starhaven.event." + kind.key() + ".warning", state.left)
                    .withStyle(ChatFormatting.GOLD), false);
                p.playNotifySound(ModSounds.STORM_WARNING, SoundSource.AMBIENT, 1f, kind == Kind.SOLAR_FLARE ? 1.4f : 0.8f);
                Hints.show(p, kind.key());
            } else {
                p.displayClientMessage(Component.translatable("message.starhaven.event." + kind.key() + ".start").withStyle(ChatFormatting.RED), true);
                p.playNotifySound(ModSounds.OXYGEN_LOW, SoundSource.AMBIENT, 0.6f, kind == Kind.SOLAR_FLARE ? 1.2f : 0.7f);
            }
        }
        sync(level, state);
    }

    private static void end(ServerLevel level, EnvironmentState state) {
        Kind kind = state.kind;
        state.phase = Phase.NONE;
        state.left = 0;
        state.nextAt = state.clock + GAP_MIN_S + level.random.nextInt(GAP_SPREAD_S);
        state.setDirty();
        Starhaven.LOG.info("[environment] {} in {} is over", kind.key(), level.dimension().location());
        for (ServerPlayer p : level.players()) {
            p.displayClientMessage(Component.translatable("message.starhaven.event." + kind.key() + ".end").withStyle(ChatFormatting.AQUA), true);
            com.starhaven.advancement.Milestones.award(p, "weathered_" + kind.key());
        }
        sync(level, state);
    }

    /** Stops an event at once (tests; switching the game rule off lets a running one finish). */
    public static void clear(ServerLevel level) {
        EnvironmentState state = EnvironmentState.get(level);
        state.phase = Phase.NONE;
        state.left = 0;
        state.setDirty();
        sync(level, state);
    }

    public static void sync(ServerLevel level, EnvironmentState state) {
        Banner b = state.phase == Phase.NONE ? new Banner("", 0, 0) : new Banner(state.kind.key(), state.phase.ordinal(), state.left);
        for (ServerPlayer p : level.players()) if (ServerPlayNetworking.canSend(p, Banner.TYPE)) ServerPlayNetworking.send(p, b);
    }

    /** A player arriving in a world during an event sees its banner at once. */
    public static void arrived(ServerPlayer player) {
        EnvironmentState state = EnvironmentState.get(player.serverLevel());
        Banner b = state.phase == Phase.NONE ? new Banner("", 0, 0) : new Banner(state.kind.key(), state.phase.ordinal(), state.left);
        if (ServerPlayNetworking.canSend(player, Banner.TYPE)) ServerPlayNetworking.send(player, b);
    }

    // ------------------------------------------------------------------ the flare

    public static boolean flareActive(ServerLevel level) {
        if (!flares(level)) return false;
        EnvironmentState s = EnvironmentState.get(level);
        return s.phase == Phase.ACTIVE && s.kind == Kind.SOLAR_FLARE;
    }

    /** Solar output multiplier: 0 while a flare has the arrays tripped off, else 1. */
    public static double solarFactor(ServerLevel level) {
        return flareActive(level) ? 0 : 1;
    }

    /** How a player is sheltered from a flare: 0 none, 1 partly (a habitat without lining), 2 fully. */
    public static int flareShelter(ServerPlayer player, Breathing.Air air) {
        if (air == Breathing.Air.VESSEL || air == Breathing.Air.COCKPIT || air == Breathing.Air.VEHICLE || air == Breathing.Air.SHELTER) return 2;
        if (roofed(player.serverLevel(), BlockPos.containing(player.getEyePosition()), 3)) return 2;
        if (air == Breathing.Air.HABITAT) {
            HabitatManager habitats = HabitatManager.get(player.serverLevel());
            HabitatModule m = habitats.interiorAt(BlockPos.containing(player.getEyePosition()));
            if (m != null && HabitatManager.allHave(habitats.habitat(m), HabitatModule.Plating.RADIATION)) return 2;
            return 1;
        }
        return 0;
    }

    /** Radiation dose a flare adds this second (called once a second from the survival tick). */
    public static int flareDose(ServerPlayer player, Breathing.Air air) {
        if (player.isCreative() || player.isSpectator() || !flareActive(player.serverLevel())) return 0;
        return switch (flareShelter(player, air)) {
            case 2 -> 0;
            case 1 -> 1;
            default -> Suits.has(player, Suits.RADIATION_SHIELDING) ? 1 : 4;
        };
    }

    /** At least {@code layers} solid blocks somewhere above (within 24 blocks): shielded construction. */
    public static boolean roofed(ServerLevel level, BlockPos head, int layers) {
        int solid = 0;
        BlockPos.MutableBlockPos p = head.mutable();
        for (int i = 1; i <= 24 && solid < layers; i++) {
            p.setY(head.getY() + i);
            if (p.getY() >= level.getMaxBuildHeight()) break;
            if (level.getBlockState(p).isCollisionShapeFullBlock(level, p)) solid++;
        }
        return solid >= layers;
    }

    private static void flareReminder(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            Breathing.Air air = Breathing.air(p);
            if (flareShelter(p, air) == 0 && !p.isCreative()) {
                p.displayClientMessage(Component.translatable("message.starhaven.event.solar_flare.exposed").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    // ------------------------------------------------------------------ meteors

    /** Under the open sky (no block at all overhead) and not in a vehicle: where meteors can reach you. */
    public static boolean exposedToSky(ServerPlayer player) {
        if (player.getVehicle() != null || player.isSpectator()) return false;
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        return player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, eye.getX(), eye.getZ()) <= eye.getY();
    }

    private static void meteors(ServerLevel level, EnvironmentState state) {
        for (ServerPlayer p : level.players()) {
            if (!exposedToSky(p) || level.random.nextInt(3) != 0) continue;
            double angle = level.random.nextDouble() * Math.PI * 2, dist = 2 + level.random.nextDouble() * 12;   // now and then close enough to hurt (2.5 blocks)
            int x = Mth.floor(p.getX() + Math.cos(angle) * dist), z = Mth.floor(p.getZ() + Math.sin(angle) * dist);
            impact(level, x, z, state);
        }
    }

    /** One meteor strike at a column. Never breaks a block; never lands within 4 blocks of a habitat. */
    public static boolean impact(ServerLevel level, int x, int z, EnvironmentState state) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
        if (top.getY() <= level.getMinBuildHeight()) return false;
        AABB near = new AABB(top).inflate(4);
        for (HabitatModule m : HabitatManager.get(level).modules()) if (m.box().intersects(near)) return false;
        Vec3 at = Vec3.atBottomCenterOf(top);
        // the streak down from the sky, the flash and the puff of dust
        for (int i = 0; i < 12; i++) {
            double h = i * 2.5;
            level.sendParticles(ParticleTypes.FLAME, at.x + h * 0.4, at.y + h, at.z + h * 0.2, 1, 0.05, 0.05, 0.05, 0);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.3, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.3, at.z, 8, 0.6, 0.2, 0.6, 0.01);
        level.playSound(null, top, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 0.7f, 1.4f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(top).inflate(2.5))) {
            if (e instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) continue;
            e.hurt(level.damageSources().explosion(null, null), 5f);
        }
        if (level.random.nextInt(10) < 3) {
            ItemEntity fragment = new ItemEntity(level, at.x, at.y + 0.2, at.z, new ItemStack(Items.IRON_NUGGET, 1 + level.random.nextInt(3)));
            level.addFreshEntity(fragment);
        }
        if (state != null) {
            state.impacts++;
            state.setDirty();
        }
        return true;
    }

    // ------------------------------------------------------------------ readiness (Habitat Overview)

    /** The event now in this world ({@code NONE} if none), and its seconds left. */
    public static EnvironmentState state(ServerLevel level) {
        return EnvironmentState.get(level);
    }
}

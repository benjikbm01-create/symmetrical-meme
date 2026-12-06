package com.starhaven.ancient.entity;

import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/**
 * What the three ancient guardians share: they are woken by their arena's guardian core and belong to it
 * ({@link GuardianCoreBlockEntity}: it counts the players, resets the fight when they are all gone, opens the way to the
 * reward when the guardian falls); they never leave their arena; they are never saved (a fight interrupted by the world
 * unloading starts over, with the guardian at rest); every attack is announced by a wind-up the client can see and
 * hear ({@link #ATTACK} is synced, the client times the animation from the moment it changes) and the damage lands only
 * at the end of it; and an armoured guardian opens up after its big attacks (armour drops to 0 while {@link #EXPOSED}).
 *
 * <p>Co-op: the guardian's health is scaled by the number of players who have entered the fight (up to four):
 * ×(1 + 0.6 per extra player).
 */
public abstract class AncientGuardian extends Monster {

    /** Dev screenshot runs ({@code -Dstarhaven.clientshot=true}) may show a guardian outside a fight. */
    public static final boolean DISPLAY = Boolean.getBoolean("starhaven.clientshot");

    public static final EntityDataAccessor<Integer> ATTACK = SynchedEntityData.defineId(AncientGuardian.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> EXPOSED = SynchedEntityData.defineId(AncientGuardian.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(AncientGuardian.class, EntityDataSerializers.INT);

    private static final net.minecraft.resources.ResourceLocation COOP = com.starhaven.Starhaven.id("guardian_coop");
    private static final net.minecraft.resources.ResourceLocation OPEN = com.starhaven.Starhaven.id("guardian_open");

    protected final ServerBossEvent bossBar;
    protected BlockPos corePos;
    protected BoundingBox arena;
    protected BlockPos home;
    protected int fightId;
    protected int scaledFor = 1;
    /** Ticks since the current attack began (server; the client keeps its own from the change of {@link #ATTACK}). */
    protected int attackTicks;
    /** Client: the tick count when {@link #ATTACK} last changed. */
    public int clientAttackStart;
    private int lastAttack;

    protected AncientGuardian(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        this.bossBar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        this.xpReward = 60;
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ATTACK, 0);
        b.define(EXPOSED, false);
        b.define(PHASE, 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ATTACK.equals(key) && level().isClientSide()) clientAttackStart = tickCount;
    }

    /** The attack under way (0 = none) and how far into it the client is. */
    public int attack() {
        return entityData.get(ATTACK);
    }

    public float clientAttackTime(float partial) {
        return tickCount - clientAttackStart + partial;
    }

    public boolean exposed() {
        return entityData.get(EXPOSED);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    protected void startAttack(int id) {
        entityData.set(ATTACK, id);
        attackTicks = 0;
        if (id != 0) lastAttack = id;     // 0 is every guardian's idle: the last real move is remembered across it
    }

    /** Tests and the encounter check: start an attack now (the guardian's own choice otherwise). */
    public void forceAttack(int id) {
        startAttack(id);
    }

    /** Server: ticks since the current attack began. */
    public int attackTicks() {
        return attackTicks;
    }

    /** The last move started other than idle (so "never the same move twice in a row" holds across the pause). */
    protected int lastAttack() {
        return lastAttack;
    }

    protected void setExposed(boolean open) {
        entityData.set(EXPOSED, open);
        AttributeInstance armor = getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        armor.removeModifier(OPEN);
        if (open) armor.addTransientModifier(new AttributeModifier(OPEN, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // ------------------------------------------------------------------ the core

    /** Binds the guardian to its core and arena, and scales it for the players who woke it. */
    public void bind(BlockPos core, BoundingBox arena, BlockPos home, int fightId, int players) {
        this.corePos = core;
        this.arena = arena;
        this.home = home;
        this.fightId = fightId;
        scaleFor(players);
        setHealth(getMaxHealth());
    }

    public int fightId() {
        return fightId;
    }

    public BoundingBox arena() {
        return arena;
    }

    /** Co-op scaling: max health ×(1 + 0.6 per extra player, up to four); current health keeps its share. */
    public void scaleFor(int players) {
        int n = Mth.clamp(players, 1, 4);
        if (n <= scaledFor && getAttribute(Attributes.MAX_HEALTH).getModifier(COOP) != null) return;
        float share = getHealth() / getMaxHealth();
        AttributeInstance max = getAttribute(Attributes.MAX_HEALTH);
        max.removeModifier(COOP);
        if (n > 1) max.addPermanentModifier(new AttributeModifier(COOP, 0.6 * (n - 1), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        scaledFor = n;
        setHealth(getMaxHealth() * share);
    }

    public int scaledFor() {
        return scaledFor;
    }

    protected GuardianCoreBlockEntity core() {
        if (corePos == null || !(level().getBlockEntity(corePos) instanceof GuardianCoreBlockEntity c)) return null;
        return c;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        // dev screenshots only: an unbound guardian placed by the screenshot harness stands still for its portrait
        if (corePos == null && DISPLAY) return;
        GuardianCoreBlockEntity core = core();
        // a guardian without its core's current fight (an old copy, a reload) does not stay
        if (core == null || !core.owns(this)) {
            discard();
            return;
        }
        if (arena != null && !AABB.of(arena).inflate(1.5).contains(position())) returnHome();
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 == 0) syncBossBar();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (corePos == null) return;
        attackTicks++;
        brain();
    }

    /** The guardian's own fight logic, once a tick on the server. */
    protected abstract void brain();

    protected void returnHome() {
        if (home == null) return;
        ((ServerLevel) level()).sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 30, 0.6, 1, 0.6, 0.05);
        teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        getNavigation().stop();
    }

    private void syncBossBar() {
        if (arena == null) return;
        AABB box = AABB.of(arena).inflate(8);
        for (ServerPlayer p : List.copyOf(bossBar.getPlayers())) if (!p.isAlive() || p.level() != level() || !box.contains(p.position())) bossBar.removePlayer(p);
        for (ServerPlayer p : ((ServerLevel) level()).getEntitiesOfClass(ServerPlayer.class, box, Player::isAlive)) bossBar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bossBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide()) return;
        bossBar.removeAllPlayers();
        GuardianCoreBlockEntity core = core();
        if (core != null) core.guardianDefeated((ServerLevel) level(), this);
    }

    /** The players fighting in the arena (alive, not creative or spectating). */
    public List<Player> fighters() {
        if (arena == null) return List.of();
        return level().getEntitiesOfClass(Player.class, AABB.of(arena).inflate(0.5),
            p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
    }

    public Player nearestFighter() {
        return fighters().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    // ------------------------------------------------------------------ never saved, never despawned, never leaves

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void checkDespawn() {}

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    // ------------------------------------------------------------------ helpers for attacks

    protected static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    /** A ring of particles on the ground (a telegraphed area). */
    protected void ring(Vec3 c, double r, ParticleOptions p, int points) {
        ServerLevel sl = (ServerLevel) level();
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            sl.sendParticles(p, c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** The ground height under a point (the arena floor). */
    protected double floorAt(Vec3 p) {
        BlockPos.MutableBlockPos m = BlockPos.containing(p).mutable();
        for (int i = 0; i < 8; i++) {
            BlockState s = level().getBlockState(m.below());
            if (!s.getCollisionShape(level(), m.below()).isEmpty()) return m.getY();
            m.move(0, -1, 0);
        }
        return p.y;
    }

    /** Whether a player stands on the ground (not in the air) — rings along the floor pass under a jump. */
    protected static boolean grounded(LivingEntity e) {
        return e.onGround() && e.getDeltaMovement().y <= 0.01;
    }

    /** A damage source of one of the ancient damage types, caused by this guardian. */
    protected DamageSource damage(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> key) {
        return new DamageSource(level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
            .getHolderOrThrow(key), this);
    }

    /** Hurts a player and, if the hit landed (not blocked, not immune), throws them. Returns whether it landed. */
    protected boolean hit(Player p, DamageSource source, float amount, Vec3 push) {
        boolean landed = p.hurt(source, amount);
        if (landed && push != null) {
            p.push(push.x, push.y, push.z);
            p.hurtMarked = true;
        }
        if (landed) onHitPlayer(p, amount);
        return landed;
    }

    /** Tests and the encounter check count landed hits. */
    protected void onHitPlayer(Player p, float amount) {
        HITS.merge(getType().toShortString() + ":" + attack(), 1, Integer::sum);
    }

    /** Landed hits per guardian and attack ({@code type:attack}), for the encounter check. */
    public static final java.util.concurrent.ConcurrentHashMap<String, Integer> HITS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Horizontal distance between a point and an entity. */
    protected static double flat(Vec3 c, LivingEntity e) {
        double dx = e.getX() - c.x, dz = e.getZ() - c.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Whether solid blocks stand between two points (cover from a blast). */
    protected boolean covered(Vec3 from, Vec3 to) {
        var hit = level().clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
    }
}

package com.starhaven.creature;

import com.starhaven.creature.Species.Trait;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * What land and air animals share ({@link LandCreature}, {@link FlyingCreature}): the species, the home spot, the
 * synced display value and rest state (perched, curled up, buried), the client animation state, sounds, and the save
 * rule of all wildlife — never written to disk unless made persistent (a name tag), so nothing is simulated or kept
 * while unloaded and natural spawning repopulates an area when a player returns. The water base
 * ({@link AquaticCreature}) does the same on top of vanilla's {@code WaterAnimal}.
 */
public abstract class WildCreature extends PathfinderMob implements Wildlife {

    private static final EntityDataAccessor<Byte> DISPLAY = SynchedEntityData.defineId(WildCreature.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> REST = SynchedEntityData.defineId(WildCreature.class, EntityDataSerializers.BYTE);

    protected final Species species;
    @Nullable protected BlockPos home;
    private final CreatureAnim anim = new CreatureAnim();
    @Nullable private net.minecraft.world.entity.LivingEntity foe;

    protected WildCreature(EntityType<? extends WildCreature> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        this.anim.swimPhase = (getId() * 1.7f) % Mth.TWO_PI;
        this.xpReward = species.width() > 2 ? 10 : 1;
    }

    /** Mob's constructor runs registerGoals() before the species is known; subclasses add the goals after setup. */
    protected void addGoals() {
        if (!level().isClientSide) CreatureGoals.addTo(this, goalSelector);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DISPLAY, (byte) 0);
        builder.define(REST, (byte) 0);
    }

    // ------------------------------------------------------------------ Wildlife

    @Override public PathfinderMob self() { return this; }
    @Override public Species species() { return species; }
    @Override public CreatureAnim anim() { return anim; }

    /** Stage 7J: a landed bite or rake is sent to watching clients as an entity event (the strike clip). */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide()) level().broadcastEntityEvent(this, CreatureAnim.STRIKE_EVENT);
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CreatureAnim.STRIKE_EVENT) anim.strike();
        else super.handleEntityEvent(id);
    }

    @Override
    public BlockPos home() {
        if (home == null) home = blockPosition();
        return home;
    }

    @Override
    public int display() {
        return entityData.get(DISPLAY);
    }

    @Override
    public void setDisplay(int value) {
        byte v = (byte) Mth.clamp(value, 0, 100);
        if (entityData.get(DISPLAY) != v) entityData.set(DISPLAY, v);
    }

    @Override
    public int restState() {
        return entityData.get(REST);
    }

    @Override
    public void setRestState(int state) {
        byte v = (byte) Mth.clamp(state, 0, 2);
        if (entityData.get(REST) != v) entityData.set(REST, v);
    }

    @Override
    @Nullable
    public net.minecraft.world.entity.LivingEntity foe() {
        return foe;
    }

    @Override
    public void setFoe(@Nullable net.minecraft.world.entity.LivingEntity foe) {
        this.foe = foe;
    }

    /** Distance (blocks, horizontal) from home. */
    protected double fromHome() {
        BlockPos h = home();
        double dx = getX() - (h.getX() + 0.5), dz = getZ() - (h.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }

    protected boolean withinRoam(double x, double z, double slack) {
        if (species.roam() <= 0) return true;
        BlockPos h = home();
        double dx = x - (h.getX() + 0.5), dz = z - (h.getZ() + 0.5);
        double r = species.roam() + slack;
        return dx * dx + dz * dz <= r * r;
    }

    // ------------------------------------------------------------------ life

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        home = blockPosition();
        if (reason == MobSpawnType.NATURAL && species.has(Trait.RARE)) CreatureSpawning.noteRareSpawn(species, level.getLevel());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            anim.tick(this, species, animSpeed(), display(), restState() != 0);
            return;
        }
        if (home == null) home = blockPosition();
        if (species.has(Trait.AMPHIBIOUS) && isInWater()) setAirSupply(getMaxAirSupply());   // shore animals breathe in water
    }

    /** Blocks per tick that count as full speed for the walk/wing cycle. */
    protected abstract float animSpeed();

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(species.renderExtent());
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return species.groupMax();
    }

    @Override
    public boolean isPushable() {
        return species.width() < 2 && restState() != 2 && super.isPushable();
    }

    /**
     * Herd and drifter species in vanilla's persistent creature category (Mossback, Cloudbell) do not randomly despawn
     * while their chunk is loaded, like vanilla animals: that category refills only every 20 s, so a random despawn
     * would empty the herds. They still vanish when the chunk unloads (they are never saved) and still count toward
     * the category's cap. Everything else despawns like fish.
     */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !species.category().isPersistent();
    }

    /** Stage 7F: hostile wildlife leaves on Peaceful, like monsters. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return species.temperament() == Species.Temperament.HOSTILE;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return species.has(Trait.HEAT_PROOF) || super.fireImmune();
    }

    /** Wildlife is not saved with the chunk unless made persistent (name tag): see the class comment. */
    @Override
    public boolean shouldBeSaved() {
        return (isPersistenceRequired() || requiresCustomPersistence()) && super.shouldBeSaved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            setDisplay(0);
            setRestState(0);
            CreatureGoals.provoked(this, source);       // Stage 7F: neutral and territorial animals fight back
        }
        return hurt;
    }

    // ------------------------------------------------------------------ sounds

    @Override
    public int getAmbientSoundInterval() {
        return species.ambientInterval();
    }

    @Override
    public void playAmbientSound() {
        if (restState() == 2) return;          // buried animals are quiet
        CreatureSounds.play(this, species.ambient());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.resolve(species.hurt());
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.resolve(species.death());
    }

    @Override
    protected float getSoundVolume() {
        return species.hurt().volume() > 0 ? species.hurt().volume() : 0.5f;
    }

    @Override
    public float getVoicePitch() {
        return species.hurt().pitch() * (0.9f + random.nextFloat() * 0.2f);
    }

    // ------------------------------------------------------------------ save (only when persistent)

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(p -> home = p);
    }
}

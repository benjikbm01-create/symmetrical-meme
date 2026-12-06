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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The shared base of every water-dwelling species. Server-authoritative: goals from {@link CreatureGoals} pick where
 * to go, {@link SwimControl} turns and pitches toward it at the species' turn rate, and {@link #travel} thrusts along
 * the body's heading (neutral buoyancy, water drag). Clients only animate from the movement they see (swim phase,
 * speed, turning bend, pitch) and from the synced display value.
 *
 * <p>Wildlife lives only where players are: it is never written to disk unless it was made persistent (a name tag),
 * so an unloaded chunk forgets its animals and natural spawning repopulates the area on the next visit. Nothing is
 * simulated or tracked while unloaded.
 */
public class AquaticCreature extends WaterAnimal implements Wildlife {

    private static final EntityDataAccessor<Byte> DISPLAY = SynchedEntityData.defineId(AquaticCreature.class, EntityDataSerializers.BYTE);

    private final Species species;
    @Nullable private BlockPos home;
    private boolean steering;
    private int feedTimer;
    @Nullable private net.minecraft.world.entity.LivingEntity foe;

    /** Client animation state (no client classes: plain numbers the renderer reads). */
    private final CreatureAnim anim = new CreatureAnim();

    public AquaticCreature(EntityType<? extends AquaticCreature> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        this.moveControl = new SwimControl(this);
        this.lookControl = new LookControl(this) {
            @Override
            public void tick() {
                // the head is part of the body: heading and pitch come from SwimControl
            }
        };
        // Mob's constructor runs registerGoals() before the species is known; the goals are added here instead.
        if (!level.isClientSide) CreatureGoals.addTo(this, goalSelector);
        this.anim.swimPhase = (getId() * 1.7f) % Mth.TWO_PI;
        this.xpReward = species.width() > 2 ? 10 : 1;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DISPLAY, (byte) 0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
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
    @Override public boolean inMedium() { return isInWater(); }

    @Override
    public void steer(Vec3 target, double factor) {
        moveControl.setWantedPosition(target.x, target.y, target.z, factor);
        steering = true;
    }

    @Override
    public void stopSteering() {
        moveControl.setWantedPosition(getX(), getY(), getZ(), 0);
        steering = false;
    }

    @Override
    public boolean arrived() {
        return !moveControl.hasWanted() || moveControl.getSpeedModifier() <= 0;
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
    public boolean canGo(Vec3 target) {
        BlockPos p = BlockPos.containing(target);
        if (!level().isLoaded(p) || !fits(p)) return false;
        return clear(position().add(0, getBbHeight() / 2, 0), target);
    }

    @Override
    @Nullable
    public Vec3 randomSpot(int h, int v, @Nullable Vec3 around) {
        Vec3 base = around != null ? around : position();
        for (int i = 0; i < 8; i++) {
            BlockPos p = BlockPos.containing(base.x + random.nextInt(2 * h + 1) - h, base.y + random.nextInt(2 * v + 1) - v,
                base.z + random.nextInt(2 * h + 1) - h);
            if (!level().isLoaded(p) || !CreatureSpawning.isWater(level(), p)) continue;
            if (species.has(Trait.BOTTOM_DWELLER)) {
                int k = 0;
                while (k++ < 12 && CreatureSpawning.isWater(level(), p.below())) p = p.below();
            }
            if (!fits(p)) continue;
            CreatureSpawning.Column col = CreatureSpawning.probe(level(), p, species.ceilingMax() + 4, species.floorMax() + 4);
            if (!bandOk(col, 1)) continue;
            Vec3 c = Vec3.atBottomCenterOf(p).add(0, species.has(Trait.BOTTOM_DWELLER) ? 0.05 : 0.2, 0);
            if (!clear(position().add(0, getBbHeight() / 2, 0), c.add(0, getBbHeight() / 2, 0))) continue;
            return c;
        }
        return null;
    }

    @Override
    public boolean inBand() {
        if (!isInWater()) return true;
        CreatureSpawning.Column col = CreatureSpawning.probe(level(), blockPosition(), species.ceilingMax() + 6, species.floorMax() + 6);
        return bandOk(col, 3);
    }

    @Override
    @Nullable
    public Vec3 bandFix() {
        CreatureSpawning.Column col = CreatureSpawning.probe(level(), blockPosition(), species.ceilingMax() + 6, species.floorMax() + 6);
        int dy = 0;
        if (col.ceiling() >= 0 && col.ceiling() < species.ceilingMin()) dy = -(species.ceilingMin() - col.ceiling() + 1);
        else if (col.ceiling() > species.ceilingMax() || (col.ceiling() < 0 && species.ceilingMax() < 64)) dy = 3;
        if (col.floor() >= 0 && col.floor() < species.floorMin()) dy = Math.max(dy, species.floorMin() - col.floor() + 1);
        else if (col.floor() > species.floorMax()) dy = Math.min(-2, species.floorMax() - col.floor());
        else if (col.floor() < 0 && species.floorMax() < 64) dy = -3;
        if (dy == 0) return null;
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        return position().add(look.x * 3, dy, look.z * 3);
    }

    private boolean bandOk(CreatureSpawning.Column col, int slack) {
        if (col.ceiling() >= 0 && (col.ceiling() < species.ceilingMin() - slack || col.ceiling() > species.ceilingMax() + slack)) return false;
        if (col.floor() >= 0 && (col.floor() < species.floorMin() - slack || col.floor() > species.floorMax() + slack)) return false;
        // every probe reaches past the band: nothing found means farther than the band allows (when the band is bounded)
        if (col.ceiling() < 0 && species.ceilingMax() < 64) return false;
        if (col.floor() < 0 && species.floorMax() < 64) return false;
        return true;
    }

    /** Water at the spot (and around it, for the big ones). */
    private boolean fits(BlockPos p) {
        if (!CreatureSpawning.isWater(level(), p)) return false;
        if (species.width() <= 1.2f) return true;
        int r = (int) Math.ceil(species.width() / 2);
        return CreatureSpawning.isWater(level(), p.offset(r, 0, 0)) && CreatureSpawning.isWater(level(), p.offset(-r, 0, 0))
            && CreatureSpawning.isWater(level(), p.offset(0, 0, r)) && CreatureSpawning.isWater(level(), p.offset(0, 0, -r))
            && CreatureSpawning.isWater(level(), p.above()) && CreatureSpawning.isWater(level(), p.above(2));
    }

    private boolean clear(Vec3 from, Vec3 to) {
        HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------ life

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        if (species.has(Trait.BOTTOM_DWELLER)) {
            // floor dwellers start on the floor below where the spawner put them
            BlockPos p = blockPosition();
            int k = 0;
            while (k++ < 12 && CreatureSpawning.isWater(level, p.below())) p = p.below();
            moveTo(getX(), p.getY(), getZ(), getYRot(), getXRot());
        }
        home = blockPosition();
        if (reason == MobSpawnType.NATURAL && species.has(Trait.RARE)) CreatureSpawning.noteRareSpawn(species, level.getLevel());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            Vec3 dir;
            if (species.has(Trait.DRIFTER) && moveControl.hasWanted()) {
                Vec3 to = new Vec3(moveControl.getWantedX() - getX(), moveControl.getWantedY() - getY(), moveControl.getWantedZ() - getZ());
                dir = to.lengthSqr() > 1e-4 ? to.normalize() : Vec3.ZERO;
            } else {
                dir = Vec3.directionFromRotation(getXRot(), getYRot());
            }
            Vec3 v = getDeltaMovement().add(dir.scale(getSpeed() * 0.1));
            if (species.has(Trait.BOTTOM_DWELLER) && !onGround()) v = v.add(0, -0.006, 0);   // slightly heavier than water
            setDeltaMovement(v);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void aiStep() {
        if (!isInWater() && onGround() && verticalCollision && species.width() < 2) {
            // stranded: flop back toward the water like a fish
            setDeltaMovement(getDeltaMovement().add((random.nextFloat() * 2 - 1) * 0.05f, 0.4f, (random.nextFloat() * 2 - 1) * 0.05f));
            setOnGround(false);
            hasImpulse = true;
            CreatureSounds.play(this, new Species.Sound("starhaven:creature." + species.id() + ".flop", "minecraft:entity.cod.flop", 0.6f, 1.0f));
        }
        super.aiStep();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            animateTick();
            return;
        }
        if (home == null) home = blockPosition();
        if (!steering || arrived()) steering = false;
        if (species.has(Trait.FILTER_FEEDER) && !isNoAi()) feed();
    }

    /** Filter feeders cruise with the mouth closed, then open it wide for a few seconds now and then. */
    private void feed() {
        feedTimer++;
        int cycle = 360, open = 90, t = (feedTimer + getId() * 37) % cycle;
        int target = t < open ? (int) (100 * Mth.sin(Mth.PI * t / open)) : 0;
        setDisplay(target);
        if (t == 0 && random.nextInt(3) == 0) CreatureSounds.play(this, species.signal());
    }

    private void animateTick() {
        anim.tick(this, species, (float) species.speed(), display(), false);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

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
        return species.width() < 2 && super.isPushable();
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
            CreatureGoals.provoked(this, source);       // Stage 7F: neutral and territorial animals fight back
        }
        return hurt;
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

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return species.temperament() == Species.Temperament.HOSTILE;
    }

    // ------------------------------------------------------------------ sounds

    @Override
    public int getAmbientSoundInterval() {
        return species.ambientInterval();
    }

    @Override
    public void playAmbientSound() {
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

    // ------------------------------------------------------------------ steering

    /**
     * Turns toward the wanted point at the species' turn rate (yaw and pitch), and sets the thrust: full when lined
     * up, less while turning, easing off near the target. Drifters pulse instead of swimming steadily.
     */
    static final class SwimControl extends MoveControl {
        private final AquaticCreature c;

        SwimControl(AquaticCreature c) {
            super(c);
            this.c = c;
        }

        @Override
        public void tick() {
            Species sp = c.species;
            if (!c.isInWater()) {
                c.setSpeed(0);
                return;
            }
            if (operation != Operation.MOVE_TO || speedModifier <= 0) {
                c.setSpeed(c.getSpeed() * 0.8f);
                c.setXRot(rotlerp(c.getXRot(), 0, 1.5f));
                return;
            }
            double dx = wantedX - c.getX(), dy = wantedY - c.getY(), dz = wantedZ - c.getZ();
            double h = Math.sqrt(dx * dx + dz * dz), dist = Math.sqrt(h * h + dy * dy);
            if (dist < Math.max(0.35, sp.width() * 0.5)) {
                operation = Operation.WAIT;
                c.setSpeed(0);
                return;
            }
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float turnRate = sp.turnRate() * (float) Math.min(1.6, Math.max(1, speedModifier));
            if (h > 0.05) {
                float ny = rotlerp(c.getYRot(), yaw, turnRate);
                c.setYRot(ny);
                c.yBodyRot = ny;
                c.yHeadRot = ny;
            }
            float pitch = Mth.clamp((float) -(Mth.atan2(dy, h) * Mth.RAD_TO_DEG), -sp.maxPitch(), sp.maxPitch());
            c.setXRot(rotlerp(c.getXRot(), pitch, turnRate * 0.7f));
            float off = Mth.degreesDifferenceAbs(c.getYRot(), yaw);
            float align = sp.has(Trait.DRIFTER) ? 1 : Mth.clamp(Mth.cos(off * Mth.DEG_TO_RAD), 0.15f, 1);
            float ease = (float) Mth.clamp(dist / 2.5, 0.35, 1);
            float pulse = 1;
            if (sp.has(Trait.DRIFTER)) {
                pulse = 0.15f + 0.85f * Math.max(0, Mth.sin(c.tickCount * sp.beat() + c.getId()));
            }
            c.setSpeed((float) (sp.speed() * speedModifier * align * ease * pulse));
        }
    }
}

package com.starhaven.vehicle;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Strider Exosuit: a walking exploration suit you sit inside. It walks where you look (WASD like on foot, a little
 * faster), steps up whole blocks without jumping, shields you from vacuum, cold, radiation and dust, and makes you a
 * much faster miner with longer reach. With the Drill Arm, mined ore and rock go straight into its storage; with Jump
 * Jets, holding jump in the air lifts you up cliffs. Battery: 30,000 E (about 20 minutes of walking).
 */
public class ExosuitEntity extends VehicleEntity {

    public static final int CAPACITY = 30_000;
    public static final double WALK_SPEED = 0.17;
    private static final ResourceLocation MINING = Starhaven.id("exosuit_mining");
    private static final ResourceLocation REACH = Starhaven.id("exosuit_reach");

    /** Walk cycle for the renderer (client). */
    public float walkPhase, walkPhaseO, walkAmount;
    private int boostTicks;
    /** Stage 7J: the jump jets are firing (server's boostTicks, sent when it starts or stops) for every client's flames. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> JETS = net.minecraft.network.syncher.SynchedEntityData
        .defineId(ExosuitEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JETS, false);
    }

    public ExosuitEntity(EntityType<? extends ExosuitEntity> type, Level level) {
        super(type, level);
    }

    @Override public int baseCapacity() { return CAPACITY; }
    @Override public int baseCargo() { return 18; }
    @Override public int kind() { return 1; }
    @Override public double cameraDistance() { return 5.0; }
    @Override protected double seatUp() { return VehicleSeats.EXOSUIT_UP; }
    @Override protected double seatForward() { return VehicleSeats.EXOSUIT_FORWARD; }
    @Override protected double[] hull() { return new double[]{VehicleSeats.EXOSUIT_NOSE, VehicleSeats.EXOSUIT_TAIL, VehicleSeats.EXOSUIT_HALF_WIDTH, VehicleSeats.EXOSUIT_HEIGHT}; }

    // the stride as drawn (client): the torso rises and sways a little with each step; the pilot rides along
    @Override public float riderRoll(float partial) { return Mth.sin(Mth.lerp(partial, walkPhaseO, walkPhase)) * 2.5f * walkAmount; }
    @Override public float riderLift(float partial) { return Math.abs(Mth.sin(Mth.lerp(partial, walkPhaseO, walkPhase))) * 0.07f * walkAmount; }

    @Override
    public float maxUpStep() {
        return 1.1f;
    }

    @Override
    protected void drive(VehicleControls.Input input) {
        Entity pilot = getControllingPassenger();
        boolean power = energy() > 0;
        // The suit turns to where its pilot looks.
        if (pilot != null) setYRot(steerToward(getYRot(), pilot.getYRot(), 6f, 60f, 8f));
        Vec3 move = new Vec3(input.strafe(), 0, input.forward());
        if (move.lengthSqr() > 1) move = move.normalize();
        Vec3 world = power ? move.scale(WALK_SPEED).yRot(-getYRot() * Mth.DEG_TO_RAD) : Vec3.ZERO;
        Vec3 v = getDeltaMovement();
        double vy = v.y - gravity();
        if (onGround()) {
            vy = -0.04;
            if (input.jump() && power) vy = 0.42;
        } else if (input.jump() && power && has(VehicleUpgrade.JUMP_JETS) && energy() > 40) {
            vy = Math.min(0.32, vy + gravity() + 0.05);           // jets: climb while jump is held
            VehicleControls.boost(this);
        }
        double drag = onGround() ? 0.55 : 0.9;
        setDeltaMovement(v.x * drag + world.x * (1 - drag), Math.max(vy, -2.5), v.z * drag + world.z * (1 - drag));
    }

    /** Server: the pilot is firing the jump jets this tick. */
    public void boost() {
        if (!has(VehicleUpgrade.JUMP_JETS) || !drain(6)) return;
        boostTicks = 3;
        fallDistance = 0;
        if (driver() != null) driver().fallDistance = 0;
        // Stage 7 mix: once a second (a 1.5 s take every 6 ticks stacked five copies, +7 dB over the music)
        if (tickCount % 20 == 0) level().playSound(null, blockPosition(), ModSounds.EXOSUIT_JETS, SoundSource.NEUTRAL, 0.45f, 1.0f);
    }

    public boolean boosting() {
        return level().isClientSide() ? entityData.get(JETS) : boostTicks > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            walkPhaseO = walkPhase;
            double moved = new Vec3(getX() - xo, 0, getZ() - zo).length();
            walkAmount = Mth.lerp(0.3f, walkAmount, (float) Math.min(1, moved / WALK_SPEED));
            walkPhase += (float) moved * 2.2f;
            return;
        }
        if (boostTicks > 0) boostTicks--;
        entityData.set(JETS, boostTicks > 0);
        if (!drilled.isEmpty()) collectDrilled();
        if (driver() instanceof ServerPlayer sp) {
            applyPilotBonuses(sp, true);
            double moved = new Vec3(getX() - xo, 0, getZ() - zo).length();
            if (moved > 0.05 && onGround() && tickCount % 9 == 0) {
                level().playSound(null, blockPosition(), ModSounds.EXOSUIT_STEP, SoundSource.NEUTRAL, 0.7f, 0.9f + random.nextFloat() * 0.2f);
            }
        }
        fallDistance = 0;    // the legs absorb falls; the pilot is strapped in
    }

    /** Mining bonuses while seated (vanilla divides mining speed by 5 when not standing on ground; the suit undoes it). */
    public void applyPilotBonuses(Player pilot, boolean on) {
        AttributeInstance speed = pilot.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        AttributeInstance reach = pilot.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        boolean drill = on && has(VehicleUpgrade.DRILL_ARM) && energy() > 0;
        double mult = !on ? 0 : drill ? 24.0 : energy() > 0 ? 9.0 : 4.0;   // x5 (drill: x25) before the riding penalty
        double extra = !on ? 0 : drill ? 3.0 : 1.0;
        update(speed, MINING, mult, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        update(reach, REACH, extra, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void update(AttributeInstance a, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        if (a == null) return;
        AttributeModifier m = a.getModifier(id);
        if (amount == 0) {
            if (m != null) a.removeModifier(id);
            return;
        }
        if (m != null && m.amount() == amount) return;
        if (m != null) a.removeModifier(id);
        a.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof Player p && !level().isClientSide()) applyPilotBonuses(p, false);
    }

    @Override
    protected void boarded(ServerPlayer player) {
        level().playSound(null, blockPosition(), ModSounds.EXOSUIT_SERVO, SoundSource.NEUTRAL, 0.8f, 1.0f);
        com.starhaven.advancement.Milestones.award(player, "exosuit");
    }

    /** Blocks mined this tick whose drops the Drill Arm collects on the next tick (vanilla spawns drops after the event). */
    private final java.util.List<net.minecraft.core.BlockPos> drilled = new java.util.ArrayList<>();

    /**
     * After the pilot mines a block: the drill costs power, and with the Drill Arm the drops go into storage (what does
     * not fit stays on the ground).
     */
    public void afterMining(ServerPlayer pilot, net.minecraft.core.BlockPos pos) {
        drain(has(VehicleUpgrade.DRILL_ARM) ? 25 : 10);
        if (!has(VehicleUpgrade.DRILL_ARM)) return;
        level().playSound(null, pos, ModSounds.EXOSUIT_DRILL, SoundSource.NEUTRAL, 0.5f, 1.0f);
        drilled.add(pos.immutable());
    }

    private void collectDrilled() {
        for (net.minecraft.core.BlockPos pos : drilled) {
            for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
                ItemStack rest = cargo.addItem(item.getItem().copy());
                if (rest.isEmpty()) item.discard();
                else item.setItem(rest);
            }
        }
        drilled.clear();
    }

    @Override
    protected double energyUse(double moved, boolean occupied) {
        double use = 0;
        if (moved > 0.02) use += 1.4;
        if (occupied) use += 0.2;                                 // life support
        if (occupied && level() instanceof net.minecraft.server.level.ServerLevel sl && driver() instanceof ServerPlayer sp
            && com.starhaven.mars.MarsWorld.cold(sp) && !has(VehicleUpgrade.THERMAL_PLATING)) {
            use *= 2;                                             // heaters in the cold
        }
        return use;
    }

    public Component describe() {
        return getDisplayName();
    }
}

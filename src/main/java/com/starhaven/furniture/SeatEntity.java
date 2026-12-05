package com.starhaven.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Invisible seat used by chairs. Disappears when nobody sits on it or the chair is gone. Faces the way its chair faces
 * (its yaw); the sitter's body is held that way, like a vehicle seat, so only the head turns (Stage 7).
 */
public class SeatEntity extends Entity {

    /** Where the rider sits above this entity's position: its height (vanilla's default passenger attachment). */
    public static final double ATTACH = 0.1;

    public SeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (getPassengers().isEmpty() || level().getBlockState(blockPosition()).isAir())) discard();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        faceForward(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        faceForward(passenger);
    }

    private void faceForward(Entity passenger) {
        if (passenger instanceof LivingEntity living) living.setYBodyRot(getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // stand up in front of the chair, else beside it, else on top of it (never inside the backrest)
        Vec3 fwd = Vec3.directionFromRotation(0, getYRot());
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        for (Vec3 o : new Vec3[]{fwd, side, side.reverse(), fwd.reverse()}) {
            Vec3 at = position().add(o);
            for (int dy = 0; dy <= 1; dy++) {
                Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), level(),
                    BlockPos.containing(at.x, Mth.floor(getY()) + dy, at.z), true);
                if (safe == null) continue;
                AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(safe);
                if (level().noCollision(passenger, box)) return safe;
            }
        }
        return new Vec3(getX(), Mth.floor(getY()) + 1.0, getZ());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}

package com.starhaven.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starhaven.ship.CockpitVehicle;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Riders move with the drawn vehicle body (Stage 7, see {@link CockpitVehicle}). The vehicle already puts the seat
 * where its tilted model has it; here the seated body is turned about that seat by the same tilt, and the first-person
 * eye is moved to where the tilted head is. The view direction stays the player's own (no camera roll): the head is
 * carried by the cab, the eyes still look where the mouse points.
 */
public final class RiderTilt {

    private RiderTilt() {}

    /** The tilt of the vehicle {@code rider} sits in, as a world-space rotation about the seat, or null if upright. */
    public static Quaternionf of(Entity rider, float partial) {
        if (!(rider.getVehicle() instanceof CockpitVehicle cv)) return null;
        float pitch = cv.riderPitch(partial), roll = cv.riderRoll(partial);
        if (pitch == 0 && roll == 0) return null;
        Entity v = rider.getVehicle();
        float frame = (180.0F - Mth.rotLerp(partial, v.yRotO, v.getYRot())) * Mth.DEG_TO_RAD;
        return new Quaternionf().rotateY(frame).rotateX(pitch * Mth.DEG_TO_RAD).rotateZ(roll * Mth.DEG_TO_RAD).rotateY(-frame);
    }

    /** Height of the seat above the rider's feet (the rider's vehicle attachment, 0.6 blocks for a player). */
    public static double seatAboveFeet(Entity rider) {
        return rider.getVehicleAttachmentPoint(rider.getVehicle()).y;
    }

    /** Called at the start of LivingEntityRenderer.setupRotations: the pose stack is at the feet, scaled by {@code scale}. */
    public static void applyToBody(Entity rider, PoseStack pose, float partial, float scale) {
        Quaternionf q = of(rider, partial);
        if (q == null) return;
        float seat = (float) (seatAboveFeet(rider) / Math.max(1e-3f, scale));
        pose.translate(0, seat, 0);
        pose.mulPose(q);
        pose.translate(0, -seat, 0);
    }

    /** How far the first-person eye moves when the seated body tilts about the seat. */
    public static Vec3 eyeOffset(Entity rider, float partial) {
        Quaternionf q = of(rider, partial);
        if (q == null) return Vec3.ZERO;
        float up = (float) (rider.getEyeHeight() - seatAboveFeet(rider));
        Vector3f eye = q.transform(new Vector3f(0, up, 0));
        return new Vec3(eye.x, eye.y - up, eye.z);
    }
}

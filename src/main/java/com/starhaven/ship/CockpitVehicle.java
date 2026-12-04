package com.starhaven.ship;

/**
 * A vehicle the player sits inside and looks out of (spacecraft, rover, exosuit, submersible).
 *
 * <p>The view standard, enforced when the geometry is generated ({@code tools/art/generate_ship_textures.py},
 * {@code check_cockpit}): the seated eye sits in a hollow cabin with at least 2.5 texels to the nearest opaque surface,
 * the forward cone (±24° yaw, -10°..+20° pitch) and the side cones (55°..100° either way) see out through glass only,
 * and the head never pokes through the roof. The seated body is checked too ({@code check_occupants}: head, torso,
 * arms and legs clear of everything but the occupant's own seat). Seats come from the generated {@link CockpitSeats}
 * and {@link com.starhaven.vehicle.VehicleSeats}; third-person views use {@link #cameraDistance()} so the camera frames
 * the whole vehicle instead of sitting inside it.
 *
 * <p><b>Riders move with the drawn body (Stage 7).</b> A vehicle whose model tilts or bobs while it is drawn (the
 * rover's suspension, the exosuit's stride, a spacecraft pitching on the climb-out) reports that motion here. The
 * vehicle puts the seat where the tilted model has it, the client draws the seated player tilted about the seat, and
 * the first-person camera sits at the tilted eye, so the occupant stays exactly where the generator checked them in
 * the cabin. The angles are rotations in the renderer's yawed frame (before its {@code scale(-1, -1, 1)}; forward is
 * -z): {@code Axis.XP} by {@link #riderPitch} (positive = nose up), then {@code Axis.ZP} by {@link #riderRoll}.
 * They are client-side drawing state: on a dedicated server they are 0 and the seat is the generated one.
 */
public interface CockpitVehicle {

    /** Third-person camera distance in blocks while seated in this vehicle. */
    double cameraDistance();

    /** Drawn nose-up pitch of the body at this partial tick, degrees (0 = level). */
    default float riderPitch(float partial) {
        return 0;
    }

    /** Drawn roll of the body at this partial tick, degrees ({@code Axis.ZP} in the yawed frame). */
    default float riderRoll(float partial) {
        return 0;
    }
}

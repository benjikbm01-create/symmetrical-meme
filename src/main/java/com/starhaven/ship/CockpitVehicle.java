package com.starhaven.ship;

/**
 * A vehicle the player sits inside and looks out of (spacecraft now; rover and exosuit follow the same standard).
 *
 * <p>The view standard, enforced when the geometry is generated ({@code tools/art/generate_ship_textures.py},
 * {@code check_cockpit}): the seated eye sits in a hollow cabin with at least 2.5 texels to the nearest opaque surface,
 * the forward cone (±24° yaw, -10°..+20° pitch) and the side cones (55°..100° either way) see out through glass only,
 * and the head never pokes through the roof. Seats come from the generated {@link CockpitSeats}; third-person views
 * use {@link #cameraDistance()} so the camera frames the whole vehicle instead of sitting inside it.
 */
public interface CockpitVehicle {

    /** Third-person camera distance in blocks while seated in this vehicle. */
    double cameraDistance();
}

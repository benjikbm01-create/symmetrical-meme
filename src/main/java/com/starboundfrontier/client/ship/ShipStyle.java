package com.starboundfrontier.client.ship;

import com.starboundfrontier.StarboundFrontier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

/**
 * Per-hull rendering parameters for {@link SpacecraftRenderer}.
 *
 * @param layer          baked model layer (registered from {@link ShipGeometry})
 * @param texture        albedo atlas
 * @param lights         steady emissive layer (cabin glass, nav lights, floodlights)
 * @param strobe         blinking emissive layer (anti-collision beacons)
 * @param thrust         emissive layer for nozzle throats and exhaust plumes
 * @param shadowRadius   ground shadow radius in blocks
 * @param gearRetraction how far the landing gear retracts in flight, in texels
 * @param flightPitch    nose-up pitch in degrees while climbing out (0 for vertical hulls)
 * @param pitchPivot     height of the pitch pivot above the feet, in blocks
 * @param cullMargin     extra culling margin around the hitbox, in blocks (the model is larger than the hitbox)
 */
public record ShipStyle(ModelLayerLocation layer, ResourceLocation texture, ResourceLocation lights,
                        ResourceLocation strobe, ResourceLocation thrust, float shadowRadius, float gearRetraction,
                        float flightPitch, float pitchPivot, float cullMargin) {

    public static ShipStyle of(String name, float shadowRadius, float gearRetraction, float flightPitch,
                               float pitchPivot, float cullMargin) {
        return new ShipStyle(new ModelLayerLocation(StarboundFrontier.id(name), "main"),
            texture(name, ""), texture(name, "_lights"), texture(name, "_strobe"), texture(name, "_thrust"),
            shadowRadius, gearRetraction, flightPitch, pitchPivot, cullMargin);
    }

    private static ResourceLocation texture(String name, String suffix) {
        return StarboundFrontier.id("textures/entity/" + name + suffix + ".png");
    }
}
